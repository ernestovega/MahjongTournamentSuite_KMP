package com.etologic.mahjongtournamentsuite.presentation

import androidx.compose.runtime.Composable
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.etologic.mahjongtournamentsuite.presentation.components.EntranceScope
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollScope
import com.etologic.mahjongtournamentsuite.presentation.platform.SAVED_ROUTES
import com.etologic.mahjongtournamentsuite.presentation.platform.SessionStateStorage
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedScreen
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

/** Adds a screen to the graph. The screen also gets its own scope for the saved scroll positions. */
internal inline fun <reified T : Any> NavGraphBuilder.screen(
    crossinline content: @Composable (NavBackStackEntry) -> Unit,
) {
    // The name of the route class, without "Route", is the name of the screen in the analytics.
    val screenName = T::class.simpleName.orEmpty().removeSuffix("Route")
    composable<T> { entry ->
        TrackedScreen(screenName) {
            ScrollScope(entry.destination.route.orEmpty()) { EntranceScope { content(entry) } }
        }
    }
}

private class RouteKind<T : Any>(
    val name: String,
    val serializer: KSerializer<T>,
    val read: (NavBackStackEntry) -> T?,
    /** What a page refresh keeps of a route of this kind. */
    val saved: (T) -> T,
)

private inline fun <reified T : Any> kind(crossinline saved: (T) -> T = { it }): RouteKind<T> = RouteKind(
    name = T::class.simpleName.orEmpty(),
    serializer = serializer<T>(),
    read = { entry -> if (entry.destination.hasRoute<T>()) saved(entry.toRoute<T>()) else null },
    saved = { saved(it) },
)

private val savedKinds: List<RouteKind<*>> = listOf(
    kind<TournamentsRoute>(),
    kind<PlayerBaseRoute>(),
    kind<OrganizationsRoute>(),
    // The players opened over the tournament once. A restored tournament does not open them again.
    kind<TournamentRoute> { it.copy(openPlayers = false) },
    kind<RegistrationsRoute>(),
    kind<PlayerCountRoute>(),
    kind<UsersRoute>(),
    kind<RolesRoute>(),
    kind<PlayersRoute>(),
    kind<TeamsRoute>(),
    kind<StatisticsRoute>(),
    kind<ErrorsRoute>(),
    kind<ActivityRoute>(),
    kind<RoundControlRoute>(),
    kind<RankingControlRoute>(),
    kind<TimerControlRoute>(),
    kind<TableQrControlRoute>(),
    kind<DesignSystemRoute>(),
)

/**
 * Saves the screens of the back stack, so that a page refresh opens the same screen again.
 * The splash and sign-in screens are not saved.
 */
internal class RoutePersistence(private val storage: SessionStateStorage) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Returns the saved routes, from the bottom of the back stack to the top. */
    fun load(): List<Any> {
        val text = storage.read(STORAGE_NAME) ?: return emptyList()
        return text.lineSequence().mapNotNull { line ->
            val name = line.substringBefore(' ')
            val value = line.substringAfter(' ', missingDelimiterValue = "")
            val kind = savedKinds.firstOrNull { it.name == name } ?: return@mapNotNull null
            runCatching { json.decodeFromString(kind.serializer, value) }.getOrNull()
        }.toList()
    }

    fun save(backStack: List<NavBackStackEntry>) {
        val entries = backStack.filter { it.destination !is NavGraph }
        // The first moment of the app shows only the splash screen. It must not erase the saved routes.
        if (entries.isEmpty() || entries.last().destination.hasRoute<SplashRoute>()) return
        storage.write(STORAGE_NAME, lines(entries).joinToString("\n"))
    }

    /**
     * The saved text of [backStack] with [route] opened on top: what a new tab of the browser opens, like a page
     * refresh. Null when a refresh does not keep a screen of the kind of [route].
     */
    fun textWith(backStack: List<NavBackStackEntry>, route: Any): String? {
        val kind = savedKinds.firstOrNull { it.name == route::class.simpleName } ?: return null
        val top = encodeRoute(kind, route)
        return (lines(backStack.filter { it.destination !is NavGraph }) + top).joinToString("\n")
    }

    private fun lines(entries: List<NavBackStackEntry>): List<String> = entries.mapNotNull { entry ->
        savedKinds.firstNotNullOfOrNull { kind -> encode(kind, entry) }
    }

    private fun <T : Any> encodeRoute(kind: RouteKind<T>, route: Any): String {
        @Suppress("UNCHECKED_CAST")
        val value = route as T
        return kind.name + " " + json.encodeToString(kind.serializer, kind.saved(value))
    }

    private fun <T : Any> encode(kind: RouteKind<T>, entry: NavBackStackEntry): String? {
        val route = kind.read(entry) ?: return null
        return kind.name + " " + json.encodeToString(kind.serializer, route)
    }

    private companion object {
        const val STORAGE_NAME = SAVED_ROUTES
    }
}
