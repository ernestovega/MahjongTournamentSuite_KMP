package com.etologic.mahjongtournamentsuite.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.browser.window

private external fun encodeURIComponent(value: String): String

/**
 * Where each application lives on the site. With a [tournamentId] the address carries `?open=<id>`, which the other
 * app reads when it starts ([handoffFromUrl]) to open that tournament over the screens it had.
 */
private fun SuiteApp.path(tournamentId: String?): String {
    val base = appBasePath(this)
    return if (tournamentId == null) base else base + "?$OPEN_PARAMETER=" + encodeURIComponent(tournamentId)
}

/** The address where [app] lives on the site. */
internal fun appBasePath(app: SuiteApp): String = when (app) {
    SuiteApp.PLAYER -> "/"
    SuiteApp.ADMIN -> "/admin/"
}

private const val OPEN_PARAMETER = "open"

private external fun decodeURIComponent(value: String): String

/**
 * Reads the `?open=<id>` of a switch from the other app into [SuiteAppHandoff] for [app], and takes it out of the
 * address, so a refresh does not open the tournament again. Each web entry point calls it before it shows its app.
 */
fun handoffFromUrl(app: SuiteApp) {
    val parameters = window.location.search.removePrefix("?").split('&').filter { it.isNotBlank() }
    val open = parameters.firstOrNull { it.startsWith("$OPEN_PARAMETER=") } ?: return
    val rest = parameters - open
    val search = if (rest.isEmpty()) "" else rest.joinToString("&", prefix = "?")
    window.history.replaceState(null, "", window.location.pathname + search + window.location.hash)
    decodeURIComponent(open.substringAfter('=')).takeIf { it.isNotBlank() }?.let { SuiteAppHandoff.request(app, it) }
}

@Composable
actual fun rememberAppSwitcher(): ((SuiteApp) -> Unit)? = remember {
    { app -> window.location.assign(app.path(SuiteAppHandoff.take(app))) }
}

actual fun leaveAdminForPlayerApp(signIn: Boolean): Boolean {
    if (!window.location.pathname.startsWith("/admin")) return false
    window.location.replace(if (signIn) "/?signin=1" else "/")
    return true
}

actual val appSwitchLeavesPage: Boolean = true

// Without the opener the new tab starts with its own session storage, like a link opened in a new tab.
actual val appTabOpener: ((app: SuiteApp, tournamentId: String?) -> Unit)? = { app, tournamentId ->
    window.open(app.path(tournamentId), "_blank", "noopener")
}
