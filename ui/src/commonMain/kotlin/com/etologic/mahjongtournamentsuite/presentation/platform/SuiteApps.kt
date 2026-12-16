package com.etologic.mahjongtournamentsuite.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The two applications of the suite. Everyone uses the player app. Admins and editors also use the admin app. */
enum class SuiteApp {
    PLAYER,
    ADMIN,
}

/**
 * Opens the other application of the suite. On the web both live on the same site: the player app at `/` and the
 * admin app at `/admin/`, with one shared session. On Android, iOS and the desktop the one app of the suite holds both
 * and switches between them. Null where the admin app runs on its own (`:adminApp:run`).
 */
@Composable
expect fun rememberAppSwitcher(): ((SuiteApp) -> Unit)?

/** Replaces the switcher of the platform. The UI tests use it, because the desktop has none. */
val LocalSuiteAppSwitcher = staticCompositionLocalOf<((SuiteApp) -> Unit)?> { null }

/** The switcher of [LocalSuiteAppSwitcher], or else the one of the platform. */
@Composable
fun currentAppSwitcher(): ((SuiteApp) -> Unit)? = LocalSuiteAppSwitcher.current ?: rememberAppSwitcher()

/**
 * The admin app on the web and in the Android app has no sign-in of its own: it signs in through the player app. Goes
 * to the player app, to its sign-in when [signIn] is true, and returns true. Returns false where the admin app keeps
 * its own sign-in: `:adminApp:run` on the desktop, and the local dev server, which serves the admin app at the root.
 */
expect fun leaveAdminForPlayerApp(signIn: Boolean): Boolean

/**
 * True where the switch to the other application loads another page: the web. The app that leaves must not change its
 * screens after the switch, because a back in the browser history stops the load of the other page.
 */
expect val appSwitchLeavesPage: Boolean

/**
 * Opens [app] in a new tab of the browser, on the tournament [tournamentId] when there is one, for the wheel or
 * Ctrl+click on the button of the other app. Null where the apps have no tabs: everywhere but the web.
 */
expect val appTabOpener: ((app: SuiteApp, tournamentId: String?) -> Unit)?

/**
 * The tournament that the other application opens after a switch, so a button in a tournament lands on the same
 * tournament in the other app (Ernesto, 2026-12-14). The app that leaves sets it with [request]; the app that comes
 * takes it with [take] once its list of tournaments is open, and opens the tournament over it. On the web the switch
 * puts it in the address of the other page instead (see rememberAppSwitcher), which sets it again when it starts.
 */
object SuiteAppHandoff {
    /** A tournament that [app] opens next. */
    data class Request(val app: SuiteApp, val tournamentId: String)

    private val pending = MutableStateFlow<Request?>(null)

    /** The request that waits for its app, or null. */
    val requests: StateFlow<Request?> = pending.asStateFlow()

    fun request(app: SuiteApp, tournamentId: String) {
        pending.value = Request(app, tournamentId)
    }

    /** The tournament that waits for [app], which leaves the queue, or null when there is none for it. */
    fun take(app: SuiteApp): String? {
        val request = pending.value?.takeIf { it.app == app } ?: return null
        return if (pending.compareAndSet(request, null)) request.tournamentId else null
    }
}
