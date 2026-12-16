package com.etologic.mahjongtournamentsuite.presentation

import androidx.navigation.NavDestination.Companion.hasRoute
import com.etologic.mahjongtournamentsuite.presentation.navigation.RouteKind
import com.etologic.mahjongtournamentsuite.presentation.navigation.RoutePersistence
import com.etologic.mahjongtournamentsuite.presentation.navigation.routeKind
import com.etologic.mahjongtournamentsuite.presentation.platform.SessionStateStorage

/** The screens that a page refresh opens again. */
internal val savedKinds: List<RouteKind<*>> = listOf(
    routeKind<TournamentsRoute>(),
    routeKind<PlayerBaseRoute>(),
    routeKind<OrganizationsRoute>(),
    // The players opened over the tournament once. A restored tournament does not open them again.
    routeKind<TournamentRoute> { it.copy(openPlayers = false) },
    routeKind<RegistrationsRoute>(),
    routeKind<PlayerCountRoute>(),
    routeKind<UsersRoute>(),
    routeKind<RolesRoute>(),
    routeKind<PlayersRoute>(),
    routeKind<TeamsRoute>(),
    routeKind<StatisticsRoute>(),
    routeKind<ErrorsRoute>(),
    routeKind<ActivityRoute>(),
    routeKind<RoundControlRoute>(),
    routeKind<RankingControlRoute>(),
    routeKind<TimerControlRoute>(),
    routeKind<TableQrControlRoute>(),
    routeKind<DesignSystemRoute>(),
)

/** Saves the screens of the back stack of this app, so that a page refresh opens the same screen again. */
internal fun appRoutePersistence(storage: SessionStateStorage): RoutePersistence = RoutePersistence(storage, savedKinds) { entry -> entry.destination.hasRoute<SplashRoute>() }
