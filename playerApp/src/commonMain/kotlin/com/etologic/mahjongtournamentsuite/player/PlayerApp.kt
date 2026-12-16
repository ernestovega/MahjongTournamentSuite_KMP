package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.etologic.mahjongtournamentsuite.data.di.dataModule
import com.etologic.mahjongtournamentsuite.data.di.publicRepositoriesModule
import com.etologic.mahjongtournamentsuite.data.di.telemetry
import com.etologic.mahjongtournamentsuite.data.di.useCasesModule
import com.etologic.mahjongtournamentsuite.domain.AppVersion
import com.etologic.mahjongtournamentsuite.domain.model.FeatureFlags
import com.etologic.mahjongtournamentsuite.domain.repository.FeatureFlagsRepository
import com.etologic.mahjongtournamentsuite.domain.repository.SupportRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.presentation.components.LocalAdaptiveTopBar
import com.etologic.mahjongtournamentsuite.presentation.components.LocalAppLogo
import com.etologic.mahjongtournamentsuite.presentation.components.LocalAppLogoOnDark
import com.etologic.mahjongtournamentsuite.presentation.components.LocalAppVersion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFeatureFlags
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenTransitions
import com.etologic.mahjongtournamentsuite.presentation.components.SupportForm
import com.etologic.mahjongtournamentsuite.presentation.di.AppKoin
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
import com.etologic.mahjongtournamentsuite.presentation.telemetry.ConsentGate
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackPreferenceChanges
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ProvideTextSize
import com.etologic.mahjongtournamentsuite.presentation.theme.rememberTextSizeController
import com.etologic.mahjongtournamentsuite.presentation.theme.rememberThemeController
import kotlinx.serialization.Serializable
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.app_logo
import mahjongtournamentsuite.playerapp.generated.resources.app_logo_dark
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import org.koin.core.module.Module
import org.koin.dsl.module

@Serializable
data object SplashRoute

@Serializable
data class SignInRoute(val openTournamentId: String? = null)

/** The "Need help?" form of the sign-in. [email] is the email that the sign-in had, to fill the form. */
@Serializable
data class SupportRoute(val email: String = "")

@Serializable
data object TournamentsRoute

@Serializable
data class TournamentRoute(
    val tournamentId: String,
    /** True opens the tables of the player (My tables), as the QR of the tournament does. */
    val myTables: Boolean = false,
    /** True opens the registrations (the Players tab before the draw), as the Register button of a card does. */
    val registrations: Boolean = false,
)

/** The screen of one player of a tournament. [tab] is a [PlayerTab]: the tables or the statistics of the player. */
@Serializable
data class TournamentPlayerRoute(val tournamentId: String, val slotId: Int, val tab: Int = PlayerTab.TABLES)

/** The screen of one team of a tournament: its place, its players, its statistics and its tables, in one page. */
@Serializable
data class TournamentTeamRoute(val tournamentId: String, val teamId: Int)

@Serializable
data class TableRoute(val tournamentId: String, val roundId: Int, val tableId: Int)

/** The list of the combinations of the rules, opened from a table. */
@Serializable
data object CombinationsRoute

/** The usual penalties of the rules, opened from a table. */
@Serializable
data object PenaltiesRoute

/**
 * The statistics screen. [scope] is the name of a [StatisticsScope]. The other values give the context of the scope.
 * A missing [slotId] means the signed-in player.
 */
@Serializable
data class StatisticsRoute(
    val scope: String,
    val tournamentId: String? = null,
    val roundId: Int? = null,
    val tableId: Int? = null,
    val slotId: Int? = null,
)

/** The presenters of the player app. The data comes from dataModule, publicRepositoriesModule and useCasesModule. */
internal val playerModule get() = module {
    factory { PlayerSessionPresenter(get(), get(), telemetry()) }
    factory { PlayerTournamentPresenter(get(), get(), get(), get()) }
    factory { PlayerTablePresenter(get(), telemetry()) }
    factory { MyTableReminderPresenter(get()) }
    factory { TableQrLinkPresenter(get()) }
    factory { PlayerRegistrationPresenter(get(), get(), get(), telemetry()) }
    factory { PlayerStatisticsPresenter(get(), get(), get(), get(), get(), telemetry()) }
}

/**
 * The whole Koin graph of the player app. Each read builds new modules: Koin keeps the single instances in the module
 * objects, so two graphs made from the same objects would share them, and closing one graph would close the network
 * client of the other (the player and admin parts of the Android app, or a player part started again).
 */
internal val playerAppModules get() = listOf(dataModule, publicRepositoriesModule, useCasesModule, playerModule)

/**
 * The player application.
 * [openTournamentId] is set when the player opened the link of a registration email.
 * [sessionStorage] keeps the open screen and the scroll positions through a page refresh.
 */
@Composable
fun PlayerApp(
    openTournamentId: String? = null,
    sessionStorage: SessionStateStorage? = null,
    appVersion: String = AppVersion.admin,
    /** True when the admin app sent the user here to sign in. */
    openSignIn: Boolean = false,
    /** True when the address was `/support`: the app opens the support form over the tournaments. */
    openSupport: Boolean = false,
    /** The registration link of the address, `/<slug>` or `/registration?...` (also the old `/inscripcion/...`): the app opens that tournament on its registrations. */
    openRegistration: RegistrationLink? = null,
    /** True on a phone or a tablet app: the score of a hand is typed on a numpad of the app, not on the system keyboard. */
    numpadEntry: Boolean = false,
    /** True in the Android app of the suite, which also holds the admin part. See [AppKoin]. */
    isolatedKoin: Boolean = false,
    /** The apps of MTS, only on the web: the page of the apps, the More option and the notice. */
    webApps: WebApps? = null,
    /** True when the address was `/download`: the app opens the page of the apps over the tournaments. */
    openApps: Boolean = false,
    /** The graph of the app. Tests put fakes over the edges of the real one. */
    modules: List<Module> = playerAppModules,
) {
    AppKoin(isolatedKoin, modules) {
        val themeController = rememberThemeController()
        val textSizeController = rememberTextSizeController()
        CompositionLocalProvider(
            LocalTelemetry provides (getKoin().getOrNull<Telemetry>() ?: NoTelemetry),
            LocalThemeController provides themeController,
            LocalAppVersion provides appVersion,
            LocalScrollPositionStore provides remember(sessionStorage) { sessionStorage?.let { ScrollPositionStore(it) } },
            LocalAppLogo provides painterResource(Res.drawable.app_logo),
            LocalAppLogoOnDark provides painterResource(Res.drawable.app_logo_dark),
            LocalAdaptiveTopBar provides true,
            LocalNumpadEntry provides numpadEntry,
            LocalWebApps provides webApps,
            LocalFeatureFlags provides koinInject<FeatureFlagsRepository>().let { repository ->
                produceState(FeatureFlags()) { value = repository.load() }.value
            },
        ) {
            ProvideAppLanguage {
                // The user cannot enter before accepting the anonymous analytics.
                ConsentGate {
                    TrackPreferenceChanges()
                    // The text size of the app goes on top of the one of the system (UX review for older players, 5-dic-2026).
                    ProvideTextSize(textSizeController) {
                        MtsTheme(useDarkTheme = themeController.isDarkTheme) {
                            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                PlayerNavigation(openTournamentId, sessionStorage, openSignIn, openSupport, openRegistration, openApps)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerNavigation(
    openTournamentId: String?,
    sessionStorage: SessionStateStorage?,
    openSignIn: Boolean,
    openSupport: Boolean,
    openRegistration: RegistrationLink?,
    openApps: Boolean,
) {
    val navController = rememberNavController()
    val routePersistence = remember(sessionStorage) { sessionStorage?.let { appRoutePersistence(it) } }
    // The saved routes are read one time, before the first navigation changes them.
    val restoredRoutes = remember(routePersistence) { routePersistence?.load().orEmpty() }
    LaunchedEffect(navController, routePersistence) {
        routePersistence ?: return@LaunchedEffect
        navController.currentBackStack.collect { routePersistence.save(it) }
    }

    // On the web the wheel or Ctrl+click on a control that opens a screen opens it in a new tab of the browser.
    val textWith = remember(routePersistence) { routePersistence?.let { it::textWith } }
    val newTabOpener = rememberNewTabOpener(SuiteApp.PLAYER, navController, textWith)

    Box(Modifier.fillMaxSize()) {
        // While the button "Go to my table" shows over every screen, the lists end above it, so it covers no row.
        CompositionLocalProvider(
            LocalFabClearance provides if (MyTableButtonState.shown) FabClearance else 0.dp,
            LocalNewTabOpener provides newTabOpener,
        ) {
            PlayerNavHost(navController, openTournamentId, restoredRoutes, openSignIn, openSupport, openRegistration, openApps)
        }
        // On the web the back and forward of the browser move through the screens like the back of the app.
        BrowserHistory(navController)
        // The button of a tournament in the admin app opens the same tournament here (Ernesto, 2026-12-14).
        SuiteAppHandoffEffect(SuiteApp.PLAYER, navController, ready = { it.holdsList<TournamentsRoute>() }) { id ->
            navController.showTournamentOverList<TournamentsRoute, TournamentRoute>(TournamentRoute(id)) { it.tournamentId }
        }
        // Over every screen: the table of the player when a round of the player starts soon or is in play.
        MyTableReminder(navController, sessionStorage)
        // One time, when the app shows a language that was translated with AI.
        AiTranslationNotice(onContact = { navController.navigate(SupportRoute()) })
        // The dialog of the apps that "Get the app" opens, on whatever screen it was pressed.
        AppsDialog()
    }
}

@Composable
private fun PlayerNavHost(
    navController: NavHostController,
    openTournamentId: String?,
    restoredRoutes: List<Any>,
    openSignIn: Boolean,
    openSupport: Boolean,
    openRegistration: RegistrationLink?,
    openApps: Boolean,
) {
    NavHost(
        navController = navController,
        startDestination = SplashRoute,
        enterTransition = { ScreenTransitions.enter },
        exitTransition = { ScreenTransitions.exit },
    ) {
        screen<SplashRoute> { SplashScreen(navController, openTournamentId, restoredRoutes, openSignIn, openSupport, openRegistration, openApps) }
        screen<SignInRoute> { entry ->
            val route = entry.toRoute<SignInRoute>()
            SignInScreen(navController, route.openTournamentId)
        }
        screen<SupportRoute> { entry ->
            val supportRepository = koinInject<SupportRepository>()
            SupportForm(
                app = "player",
                initialEmail = entry.toRoute<SupportRoute>().email,
                onSend = supportRepository::send,
                onBack = { navController.popBackStack() },
            )
        }
        screen<AppsRoute> { AppsScreen() }
        screen<TournamentsRoute> { TournamentsScreen(navController) }
        screen<TournamentRoute> { entry ->
            val route = entry.toRoute<TournamentRoute>()
            TournamentScreen(navController, route.tournamentId, myTables = route.myTables, registrations = route.registrations)
        }
        screen<TournamentPlayerRoute> { entry -> TournamentPlayerScreen(navController, entry.toRoute<TournamentPlayerRoute>()) }
        screen<TournamentTeamRoute> { entry -> TournamentTeamScreen(navController, entry.toRoute<TournamentTeamRoute>()) }
        screen<TableRoute> { entry ->
            val route = entry.toRoute<TableRoute>()
            TableScreen(navController, route.tournamentId, route.roundId, route.tableId)
        }
        screen<StatisticsRoute> { entry -> StatisticsScreen(navController, entry.toRoute<StatisticsRoute>()) }
        screen<CombinationsRoute> { CombinationsScreen(navController) }
        screen<PenaltiesRoute> { PenaltiesScreen(navController) }
    }
}
