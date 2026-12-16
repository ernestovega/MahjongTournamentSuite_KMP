package com.etologic.mahjongtournamentsuite.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteApp

/**
 * Opens the saved text of a back stack (see `RoutePersistence`) in a new tab of the browser, in [app]. Null where the
 * app has no tabs: everywhere but the web.
 */
expect fun browserTabOpener(app: SuiteApp): ((String) -> Unit)?

/**
 * The opener of [app] on the web, or null elsewhere. [textWith] gives the saved text of a back stack with a route on
 * top, like `RoutePersistence.textWith`, or null when that route cannot open in a new tab.
 */
@Composable
fun rememberNewTabOpener(
    app: SuiteApp,
    navController: NavHostController,
    textWith: ((List<NavBackStackEntry>, Any) -> String?)?,
    openTab: ((String) -> Unit)? = remember(app) { browserTabOpener(app) },
): NewTabOpener? = remember(navController, textWith, openTab) {
    if (textWith == null || openTab == null) return@remember null
    NewTabOpener { route ->
        val text = textWith(navController.currentBackStack.value, route) ?: return@NewTabOpener false
        openTab(text)
        true
    }
}

/** The click that opens the screen [route], also in a new tab of the browser (see [OpenScreen]). */
fun NavController.opening(route: Any): () -> Unit = OpenScreen(route) { navigate(route) }

/** The click on an item that opens the screen [routeOf] that item, also in a new tab of the browser. */
fun <T> NavController.openingEach(routeOf: (T) -> Any): (T) -> Unit = OpenItemScreen(routeOf) { navigate(routeOf(it)) }
