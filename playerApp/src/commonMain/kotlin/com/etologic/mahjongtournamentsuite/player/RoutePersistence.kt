package com.etologic.mahjongtournamentsuite.player

import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.presentation.navigation.RouteKind
import com.etologic.mahjongtournamentsuite.presentation.navigation.RoutePersistence
import com.etologic.mahjongtournamentsuite.presentation.navigation.openRoutes
import com.etologic.mahjongtournamentsuite.presentation.navigation.routeKind
import com.etologic.mahjongtournamentsuite.presentation.platform.SessionStateStorage

/** The screens that a page refresh opens again. */
internal val savedKinds: List<RouteKind<*>> = listOf(
    routeKind<TournamentsRoute>(),
    routeKind<TournamentRoute>(),
    routeKind<TournamentPlayerRoute>(),
    routeKind<TournamentTeamRoute>(),
    routeKind<TableRoute>(),
    routeKind<StatisticsRoute>(),
    routeKind<CombinationsRoute>(),
    routeKind<PenaltiesRoute>(),
)

/** Saves the screens of the back stack of this app, so that a page refresh opens the same screen again. */
internal fun appRoutePersistence(storage: SessionStateStorage): RoutePersistence = RoutePersistence(storage, savedKinds) { entry -> entry.destination.hasRoute<SplashRoute>() }

/** The screens of the back stack that can open again, from the bottom to the top. Sign-in and splash are left out. */
internal fun NavHostController.openRoutes(): List<Any> = openRoutes(savedKinds)

/**
 * Opens [routes] again from scratch, with the tournament list at the bottom. After a sign-in or a sign-out the screens
 * load again, so they mark the own player of the new account, or nobody.
 */
internal fun NavHostController.reopen(routes: List<Any>) {
    val stack = routes.dropWhile { it == TournamentsRoute }
    navigate(TournamentsRoute) { popUpTo(0) { inclusive = true } }
    stack.forEach { navigate(it) }
}
