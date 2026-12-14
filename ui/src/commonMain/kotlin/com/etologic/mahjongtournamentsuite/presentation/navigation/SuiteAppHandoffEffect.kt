package com.etologic.mahjongtournamentsuite.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.toRoute
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteApp
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteAppHandoff
import kotlinx.coroutines.flow.combine

/**
 * Opens in [app] the tournament that the other app asked for with [SuiteAppHandoff], once [ready] says that the screens
 * of [app] are there (its list of tournaments is open, after the splash and the sign-in). [open] gets the tournament.
 */
@Composable
fun SuiteAppHandoffEffect(
    app: SuiteApp,
    navController: NavHostController,
    ready: (backStack: List<NavBackStackEntry>) -> Boolean,
    open: (tournamentId: String) -> Unit,
) {
    val currentReady by rememberUpdatedState(ready)
    val currentOpen by rememberUpdatedState(open)
    LaunchedEffect(app, navController) {
        combine(SuiteAppHandoff.requests, navController.currentBackStack) { request, backStack -> request to backStack }
            .collect { (request, backStack) ->
                if (request?.app != app || !currentReady(backStack)) return@collect
                SuiteAppHandoff.take(app)?.let(currentOpen)
            }
    }
}

/**
 * Shows the tournament [route] over the list [L]: back to it when it is already the last tournament open, with its
 * screens, or else as a new screen over the list, so Back returns to the tournaments. [idOf] reads the tournament of a
 * route of type [T].
 */
inline fun <reified L : Any, reified T : Any> NavHostController.showTournamentOverList(route: T, idOf: (T) -> String) {
    val lastTournament = currentBackStack.value.lastOrNull { it.destination.hasRoute<T>() }
    if (lastTournament != null && idOf(lastTournament.toRoute<T>()) == idOf(route)) {
        popBackStack(lastTournament.destination.id, inclusive = false)
    } else {
        navigate(route) { popUpTo<L> { inclusive = false } }
    }
}

/** True when the screens hold the list [L]: the app passed its splash and its sign-in. */
inline fun <reified L : Any> List<NavBackStackEntry>.holdsList(): Boolean = any { it.destination.hasRoute<L>() }
