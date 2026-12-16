package com.etologic.mahjongtournamentsuite.presentation.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Opens a screen of the app in a new tab of the browser, over the screens that are open now, like a link that the
 * user opens in a new tab. Returns false when the screen cannot open there.
 */
fun interface NewTabOpener {
    fun open(route: Any): Boolean
}

/** The opener of the app on the web. Null on the other platforms, where a screen never opens in a new tab. */
val LocalNewTabOpener = staticCompositionLocalOf<NewTabOpener?> { null }

/**
 * For a control that opens the screen [route]: on the web, a click with the wheel of the mouse, or with Ctrl (Cmd on
 * the Mac), opens that screen in a new tab of the browser, like a link, and the click does nothing in this tab. A plain
 * click goes on as usual. Without [route], or off the web, it changes nothing.
 *
 * It catches the press before the control below, so it can go on the whole control, also when its click lives deeper.
 * When one goes inside another, like a button in a card, the innermost one under the pointer opens its screen.
 */
fun Modifier.opensInNewTab(route: Any?): Modifier = if (route == null) {
    this
} else {
    this.composed {
        val opener = LocalNewTabOpener.current ?: return@composed Modifier
        val currentRoute by rememberUpdatedState(route)
        Modifier.onNewTabClick { opener.open(currentRoute) }
    }
}

/**
 * For a control with [click]: an [OpenScreen] opens its screen in a new tab of the browser ([opensInNewTab]), and an
 * [OpenElsewhere] runs its own [OpenElsewhere.inNewTab]. Any other click changes nothing.
 */
fun Modifier.opensInNewTabFor(click: (() -> Unit)?): Modifier = when (click) {
    is OpenScreen -> opensInNewTab(click.route)
    is OpenElsewhere -> onNewTabClick(click.inNewTab)
    else -> this
}

/**
 * Runs [action] instead of the click of the control for a click with the wheel of the mouse, or with Ctrl (Cmd on the
 * Mac): the gestures of a browser for a new tab. A plain click goes on as usual. Without [action] it changes nothing.
 *
 * It catches the press before the control below, so it can go on the whole control, also when its click lives deeper.
 * When one goes inside another, like a button in a card, the innermost one under the pointer runs its action.
 */
fun Modifier.onNewTabClick(action: (() -> Unit)?): Modifier = if (action == null) {
    this
} else {
    this.composed {
        val currentAction by rememberUpdatedState(action)
        val owner = remember { Any() }
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val press = awaitPointerEvent(PointerEventPass.Initial)
                    if (press.type != PointerEventType.Press || !press.asksForNewTab()) continue
                    // The outer controls see the press first, so the last one to take it is the innermost.
                    NewTabPress.owner = owner
                    press.changes.forEach { it.consume() }
                    // The click of the control must not see the rest of this press either.
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                        if (event.changes.none { it.pressed }) {
                            val inside = event.changes.all { change ->
                                change.position.x in 0f..size.width.toFloat() && change.position.y in 0f..size.height.toFloat()
                            }
                            if (inside && NewTabPress.owner === owner) {
                                NewTabPress.owner = null
                                currentAction()
                            }
                            break
                        }
                    }
                }
            }
        }
    }
}

/** The innermost control that took the last press for a new tab. Compose handles the pointer on one thread. */
private object NewTabPress {
    var owner: Any? = null
}

/** True for a press of the wheel, or of the main button with Ctrl or Cmd: the gestures of a browser for a new tab. */
internal fun PointerEvent.asksForNewTab(): Boolean = buttons.isTertiaryPressed ||
    (buttons.isPrimaryPressed && (keyboardModifiers.isCtrlPressed || keyboardModifiers.isMetaPressed))

/**
 * A click that opens the screen [route]. The controls that get it as their click also open [route] in a new tab of
 * the browser with the wheel or Ctrl+click ([opensInNewTab]). Anywhere else it is a plain click.
 */
class OpenScreen(val route: Any, private val open: () -> Unit) : () -> Unit {
    override fun invoke() = open()
}

/**
 * A click that opens something outside the screens of this app, like the other app of the suite. [inNewTab] opens it
 * in a new tab of the browser instead, for the wheel or Ctrl+click ([opensInNewTabFor]).
 */
class OpenElsewhere(val inNewTab: () -> Unit, private val open: () -> Unit) : () -> Unit {
    override fun invoke() = open()
}

/** Like [OpenScreen], for a click on an item of a list, that opens the screen [routeOf] that item. */
class OpenItemScreen<T>(val routeOf: (T) -> Any?, private val open: (T) -> Unit) : (T) -> Unit {
    override fun invoke(item: T) = open(item)
}

/** The screen that this click opens, when it is an [OpenScreen]. */
val (() -> Unit)?.screenRoute: Any?
    get() = (this as? OpenScreen)?.route

/** The click on [item]. It keeps the screen that it opens, when this is an [OpenItemScreen]. */
fun <T> ((T) -> Unit).forItem(item: T): () -> Unit {
    @Suppress("UNCHECKED_CAST")
    val link = this as? OpenItemScreen<T> ?: return { this(item) }
    val route = link.routeOf(item) ?: return { this(item) }
    return OpenScreen(route) { link(item) }
}

/** The screen that this click opens for [item], when it is an [OpenItemScreen]. */
fun <T> ((T) -> Unit)?.screenRouteFor(item: T): Any? {
    @Suppress("UNCHECKED_CAST")
    return (this as? OpenItemScreen<T>)?.routeOf?.invoke(item)
}
