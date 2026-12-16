package com.etologic.mahjongtournamentsuite

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.etologic.mahjongtournamentsuite.data.network.PublicSite
import com.etologic.mahjongtournamentsuite.domain.AppVersion
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.FeatureFlags
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.myTableQrLink
import com.etologic.mahjongtournamentsuite.domain.repository.FeatureFlagsRepository
import com.etologic.mahjongtournamentsuite.domain.repository.SupportRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.presentation.ActivityRoute
import com.etologic.mahjongtournamentsuite.presentation.DesignSystemRoute
import com.etologic.mahjongtournamentsuite.presentation.ErrorsRoute
import com.etologic.mahjongtournamentsuite.presentation.OrganizationsRoute
import com.etologic.mahjongtournamentsuite.presentation.PlayerBaseRoute
import com.etologic.mahjongtournamentsuite.presentation.PlayerCountRoute
import com.etologic.mahjongtournamentsuite.presentation.PlayersRoute
import com.etologic.mahjongtournamentsuite.presentation.RankingControlRoute
import com.etologic.mahjongtournamentsuite.presentation.RegistrationsRoute
import com.etologic.mahjongtournamentsuite.presentation.RolesRoute
import com.etologic.mahjongtournamentsuite.presentation.RoundControlRoute
import com.etologic.mahjongtournamentsuite.presentation.SignInRoute
import com.etologic.mahjongtournamentsuite.presentation.SplashRoute
import com.etologic.mahjongtournamentsuite.presentation.StatisticsRoute
import com.etologic.mahjongtournamentsuite.presentation.SupportRoute
import com.etologic.mahjongtournamentsuite.presentation.TableQrControlRoute
import com.etologic.mahjongtournamentsuite.presentation.TeamsRoute
import com.etologic.mahjongtournamentsuite.presentation.TimerControlRoute
import com.etologic.mahjongtournamentsuite.presentation.TournamentRoute
import com.etologic.mahjongtournamentsuite.presentation.TournamentsRoute
import com.etologic.mahjongtournamentsuite.presentation.UsersRoute
import com.etologic.mahjongtournamentsuite.presentation.appRoutePersistence
import com.etologic.mahjongtournamentsuite.presentation.components.BackgroundExports
import com.etologic.mahjongtournamentsuite.presentation.components.BackgroundExportsHost
import com.etologic.mahjongtournamentsuite.presentation.components.LocalAdaptiveTopBar
import com.etologic.mahjongtournamentsuite.presentation.components.LocalAppLogo
import com.etologic.mahjongtournamentsuite.presentation.components.LocalAppLogoOnDark
import com.etologic.mahjongtournamentsuite.presentation.components.LocalAppVersion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalBackgroundExports
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFeatureFlags
import com.etologic.mahjongtournamentsuite.presentation.components.ProvideCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenTransitions
import com.etologic.mahjongtournamentsuite.presentation.components.SupportForm
import com.etologic.mahjongtournamentsuite.presentation.di.AppKoin
import com.etologic.mahjongtournamentsuite.presentation.di.adminAppModules
import com.etologic.mahjongtournamentsuite.presentation.language.AiTranslationNotice
import com.etologic.mahjongtournamentsuite.presentation.language.ProvideAppLanguage
import com.etologic.mahjongtournamentsuite.presentation.navigation.BrowserHistory
import com.etologic.mahjongtournamentsuite.presentation.navigation.LocalNewTabOpener
import com.etologic.mahjongtournamentsuite.presentation.navigation.SuiteAppHandoffEffect
import com.etologic.mahjongtournamentsuite.presentation.navigation.holdsList
import com.etologic.mahjongtournamentsuite.presentation.navigation.rememberNewTabOpener
import com.etologic.mahjongtournamentsuite.presentation.navigation.screen
import com.etologic.mahjongtournamentsuite.presentation.navigation.showTournamentOverList
import com.etologic.mahjongtournamentsuite.presentation.platform.LocalScrollPositionStore
import com.etologic.mahjongtournamentsuite.presentation.platform.ScrollPositionStore
import com.etologic.mahjongtournamentsuite.presentation.platform.SessionStateStorage
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteApp
import com.etologic.mahjongtournamentsuite.presentation.platform.openRankings
import com.etologic.mahjongtournamentsuite.presentation.platform.openTableQrWindow
import com.etologic.mahjongtournamentsuite.presentation.platform.openTimer
import com.etologic.mahjongtournamentsuite.presentation.presenter.TournamentsPresenter
import com.etologic.mahjongtournamentsuite.presentation.screen.ActivityScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.DesignSystemScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.ErrorsScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.GlobalUsersScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.OrganizationsScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.PlayerBaseScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.PlayerCountScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.PlayersScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.Projection
import com.etologic.mahjongtournamentsuite.presentation.screen.ProvideProjectionLanguage
import com.etologic.mahjongtournamentsuite.presentation.screen.RankingControlScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.RankingStandaloneScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.RegistrationsScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.RolesScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.SignInScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.SplashScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.StatisticsScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TableQrControlScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TableQrProjectionScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TeamsScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TimerControlScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TimerStandaloneScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TournamentScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TournamentsScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.mainOrganizerName
import com.etologic.mahjongtournamentsuite.presentation.telemetry.ConsentGate
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackPreferenceChanges
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedScreen
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.rememberThemeController
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.app_logo
import mahjongtournamentsuite.adminapp.generated.resources.app_logo_dark
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import org.koin.core.module.Module

/** [appVersion] is the version shown to the user. The web entry point passes the web version. */
@Composable
@Preview
fun App(
    sessionStorage: SessionStateStorage? = null,
    appVersion: String = AppVersion.admin,
    /** True in the Android app of the suite, which also holds the player part. See [AppKoin]. */
    isolatedKoin: Boolean = false,
    /** The graph of the app. Tests put fakes over the real repositories. */
    modules: List<Module> = adminAppModules,
) {
    AppWithModules(isolatedKoin, modules) {
        CompositionLocalProvider(LocalAppVersion provides appVersion) {
            ProvideAppLanguage {
                MahjongTournamentSuiteApp(sessionStorage)
            }
        }
    }
}

@Composable
fun RankingApp(tournamentId: String, modules: List<Module> = adminAppModules) {
    AppWithModules(modules = modules) {
        ProvideAppLanguage {
            val themeController = rememberThemeController()
            CompositionLocalProvider(LocalThemeController provides themeController) {
                MtsTheme(useDarkTheme = themeController.isDarkTheme) {
                    // In the language chosen for the projections, not the one of the app (Ernesto, 2026-11-29).
                    ProvideProjectionLanguage(Projection.RANKING) {
                        TrackedScreen("Rankings") { RankingStandaloneScreen(tournamentId) }
                    }
                }
            }
        }
    }
}

/** The QR code of a tournament in a window of its own, to project it. It needs no data: the window gets the link. */
@Composable
fun TableQrApp(
    tournamentName: String,
    link: String,
    logoUrl: String? = null,
    organizerName: String = "",
    organizerColor: String = "",
    /** White on dark, as chosen in the menu of the "QR" button. */
    dark: Boolean = false,
    modules: List<Module> = adminAppModules,
) {
    AppWithModules(modules = modules) {
        ProvideAppLanguage {
            MtsTheme(useDarkTheme = dark) {
                ProvideProjectionLanguage(Projection.QR) {
                    TrackedScreen("TableQrProjection") { TableQrProjectionScreen(tournamentName, link, logoUrl, organizerName, organizerColor, initialDark = dark) }
                }
            }
        }
    }
}

@Composable
private fun AppWithModules(
    isolatedKoin: Boolean = false,
    modules: List<Module>,
    content: @Composable () -> Unit,
) {
    AppKoin(isolated = isolatedKoin, modules = modules) {
        val telemetry = getKoin().getOrNull<Telemetry>() ?: NoTelemetry
        CompositionLocalProvider(
            LocalTelemetry provides telemetry,
            LocalAppLogo provides painterResource(Res.drawable.app_logo),
            LocalAppLogoOnDark provides painterResource(Res.drawable.app_logo_dark),
            LocalAdaptiveTopBar provides true,
            LocalFeatureFlags provides koinInject<FeatureFlagsRepository>().let { repository ->
                produceState(FeatureFlags()) { value = repository.load() }.value
            },
        ) {
            // The screens change their layout on a phone.
            ProvideCompactLayout {
                // The user cannot enter before accepting the anonymous analytics.
                ConsentGate(content)
            }
        }
    }
}

@Composable
fun TimerApp(tournamentId: String?, initialRound: Int = 1, modules: List<Module> = adminAppModules) {
    AppWithModules(modules = modules) {
        // The Timer without a tournament has its own name, so the reports tell the two apart.
        ProvideProjectionLanguage(Projection.TIMER) {
            TrackedScreen(if (tournamentId == null) "IndependentTimer" else "Timer") {
                TimerStandaloneScreen(tournamentId = tournamentId, initialRound = initialRound)
            }
        }
    }
}

@Composable
private fun MahjongTournamentSuiteApp(sessionStorage: SessionStateStorage?) {
    val navController = rememberNavController()
    val themeController = rememberThemeController()
    val routePersistence = remember(sessionStorage) { sessionStorage?.let { appRoutePersistence(it) } }
    // The saved routes are read one time, before the first navigation changes them.
    val restoredRoutes = remember(routePersistence) { routePersistence?.load().orEmpty() }
    val scrollPositions = remember(sessionStorage) { sessionStorage?.let { ScrollPositionStore(it) } }
    // Long exports run in the scope of the app, so they go on when the user leaves the screen that started them.
    val exportScope = rememberCoroutineScope()
    val backgroundExports = remember(exportScope) { BackgroundExports(exportScope) }

    LaunchedEffect(navController, routePersistence) {
        routePersistence ?: return@LaunchedEffect
        navController.currentBackStack.collect { routePersistence.save(it) }
    }

    // On the web the wheel or Ctrl+click on a control that opens a screen opens it in a new tab of the browser.
    val textWith = remember(routePersistence) { routePersistence?.let { it::textWith } }
    val newTabOpener = rememberNewTabOpener(SuiteApp.ADMIN, navController, textWith)

    CompositionLocalProvider(
        LocalThemeController provides themeController,
        LocalScrollPositionStore provides scrollPositions,
        LocalBackgroundExports provides backgroundExports,
        LocalNewTabOpener provides newTabOpener,
    ) {
        TrackPreferenceChanges()
        MtsTheme(useDarkTheme = themeController.isDarkTheme, adminApp = true) {
            BackgroundExportsHost(backgroundExports) {
                NavHost(
                    navController = navController,
                    startDestination = SplashRoute,
                    modifier = Modifier.fillMaxSize(),
                    enterTransition = { ScreenTransitions.enter },
                    exitTransition = { ScreenTransitions.exit },
                ) {
                    screen<SplashRoute> { SplashScreen(navController = navController, restoredRoutes = restoredRoutes) }
                    screen<SignInRoute> { SignInScreen(navController = navController) }
                    screen<SupportRoute> { backStackEntry ->
                        val supportRepository = koinInject<SupportRepository>()
                        SupportForm(
                            app = "admin",
                            initialEmail = backStackEntry.toRoute<SupportRoute>().email,
                            onSend = supportRepository::send,
                            onBack = { navController.popBackStack() },
                        )
                    }
                    screen<TournamentsRoute> { TournamentsScreen(navController = navController) }
                    screen<PlayerBaseRoute> { PlayerBaseScreen(navController = navController) }
                    screen<OrganizationsRoute> { OrganizationsScreen(navController) }
                    screen<TournamentRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<TournamentRoute>()
                        TournamentScreen(
                            navController = navController,
                            tournamentId = args.tournamentId,
                            openPlayers = args.openPlayers,
                        )
                    }
                    screen<RegistrationsRoute> { backStackEntry ->
                        RegistrationsScreen(navController = navController, tournamentId = backStackEntry.toRoute<RegistrationsRoute>().tournamentId)
                    }
                    screen<PlayerCountRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<PlayerCountRoute>()
                        PlayerCountScreen(tournamentId = args.tournamentId, started = args.started, onBack = { navController.popBackStack() })
                    }
                    screen<UsersRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<UsersRoute>()
                        GlobalUsersScreen(navController = navController, editUid = args.editUid, detailUid = args.openUid)
                    }
                    screen<RolesRoute> { RolesScreen(navController) }
                    screen<PlayersRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<PlayersRoute>()
                        PlayersScreen(
                            navController = navController,
                            tournamentId = args.tournamentId,
                        )
                    }
                    screen<TeamsRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<TeamsRoute>()
                        TeamsScreen(
                            navController = navController,
                            tournamentId = args.tournamentId,
                        )
                    }
                    screen<ErrorsRoute> { ErrorsScreen(navController) }
                    // The old Round control screen is gone: the clock lives in Timer control. A page saved on it opens Timer control.
                    screen<RoundControlRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<RoundControlRoute>()
                        TimerControlScreen(
                            tournamentId = args.tournamentId,
                            initialRound = args.round,
                            onOpenProjection = { round -> openTimer(navController, args.tournamentId, round) },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    screen<TimerControlRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<TimerControlRoute>()
                        TimerControlScreen(
                            tournamentId = args.tournamentId,
                            initialRound = args.round,
                            onOpenProjection = { round -> openTimer(navController, args.tournamentId, round) },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    screen<RankingControlRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<RankingControlRoute>()
                        val tournamentsPresenter = koinInject<TournamentsPresenter>()
                        RankingControlScreen(
                            tournamentId = args.tournamentId,
                            onOpenProjection = { openRankings(navController, args.tournamentId) },
                            onBack = { navController.popBackStack() },
                            loadTournament = {
                                (tournamentsPresenter.loadTournaments() as? AppResult.Success)?.value?.firstOrNull { it.id == args.tournamentId }
                            },
                            setHideResultsFromRound = { round -> tournamentsPresenter.setHideResultsFromRound(args.tournamentId, round) },
                            setResultsRevealed = { revealed -> tournamentsPresenter.setResultsRevealed(args.tournamentId, revealed) },
                        )
                    }
                    screen<TableQrControlRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<TableQrControlRoute>()
                        val tournamentsPresenter = koinInject<TournamentsPresenter>()
                        var tournament by remember(args.tournamentId) { mutableStateOf<Tournament?>(null) }
                        LaunchedEffect(args.tournamentId) {
                            tournament = (tournamentsPresenter.loadTournaments() as? AppResult.Success)?.value?.firstOrNull { it.id == args.tournamentId }
                        }
                        val link = tournament?.myTableQrLink(PublicSite.url)
                        TableQrControlScreen(
                            tournamentName = tournament?.name,
                            link = link,
                            onOpenProjection = { dark ->
                                tournament?.let { openTableQrWindow(it.name, it.myTableQrLink(PublicSite.url), it.associationLogoUrl, it.mainOrganizerName(), it.primaryColor, dark) }
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    screen<ActivityRoute> { backStackEntry ->
                        ActivityScreen(navController, initialTournamentId = backStackEntry.toRoute<ActivityRoute>().tournamentId)
                    }
                    screen<DesignSystemRoute> { DesignSystemScreen(navController) }
                    screen<StatisticsRoute> { backStackEntry ->
                        StatisticsScreen(navController, backStackEntry.toRoute<StatisticsRoute>())
                    }
                }
                // On the web the back and forward of the browser move through the screens like the back of the app.
                BrowserHistory(navController)
                // The button of a tournament in the player app opens the same tournament here (Ernesto, 2026-12-14).
                SuiteAppHandoffEffect(SuiteApp.ADMIN, navController, ready = { it.holdsList<TournamentsRoute>() }) { id ->
                    navController.showTournamentOverList<TournamentsRoute, TournamentRoute>(TournamentRoute(id)) { it.tournamentId }
                }
                // One time, when the app shows a language that was translated with AI.
                AiTranslationNotice(onContact = { navController.navigate(SupportRoute()) })
            }
        }
    }
}
