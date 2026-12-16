package com.etologic.mahjongtournamentsuite.presentation.navigation

import com.etologic.mahjongtournamentsuite.presentation.platform.SAVED_ROUTES
import com.etologic.mahjongtournamentsuite.presentation.platform.SessionStateStorage
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteApp
import com.etologic.mahjongtournamentsuite.presentation.platform.appBasePath
import kotlinx.browser.window

private external fun encodeURIComponent(value: String): String

private external fun decodeURIComponent(value: String): String

/** The parameter of the address of a new tab with the saved screens that it opens. */
private const val SCREENS_PARAMETER = "screens"

actual fun browserTabOpener(app: SuiteApp): ((String) -> Unit)? = { screens ->
    // Without the opener the new tab starts with its own empty session storage, like a link opened in a new tab.
    window.open(appBasePath(app) + "?$SCREENS_PARAMETER=" + encodeURIComponent(screens), "_blank", "noopener")
}

/**
 * Reads the `?screens=` of a tab that [browserTabOpener] opened into [storage], where a page refresh finds its
 * screens, so the app opens them like after a refresh. The parameter leaves the address, so the tab shows the plain
 * address of the app. Each web entry point calls it before it shows its app.
 */
fun screensFromUrl(storage: SessionStateStorage) {
    val parameters = window.location.search.removePrefix("?").split('&').filter { it.isNotBlank() }
    val screens = parameters.firstOrNull { it.startsWith("$SCREENS_PARAMETER=") } ?: return
    val rest = parameters - screens
    val search = if (rest.isEmpty()) "" else rest.joinToString("&", prefix = "?")
    window.history.replaceState(null, "", window.location.pathname + search + window.location.hash)
    runCatching { decodeURIComponent(screens.substringAfter('=')) }.getOrNull()
        ?.takeIf { it.isNotBlank() }
        ?.let { storage.write(SAVED_ROUTES, it) }
}
