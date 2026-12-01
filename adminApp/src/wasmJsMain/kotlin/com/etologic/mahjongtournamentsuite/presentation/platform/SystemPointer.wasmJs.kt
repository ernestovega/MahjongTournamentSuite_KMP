package com.etologic.mahjongtournamentsuite.presentation.platform

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Compose sets the cursor of its canvas inline, so a rule with !important on a class of the page hides it, whatever
 * Compose writes there.
 */
@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(hidden) => {
        const root = document.documentElement;
        if (!document.getElementById('mts-hidden-pointer')) {
            const style = document.createElement('style');
            style.id = 'mts-hidden-pointer';
            style.textContent = 'html.mts-hidden-pointer, html.mts-hidden-pointer * { cursor: none !important; }';
            document.head.appendChild(style);
        }
        root.classList.toggle('mts-hidden-pointer', hidden);
    }""",
)
private external fun setPointerHidden(hidden: Boolean)

actual fun Modifier.hideSystemPointer(hidden: Boolean): Modifier = if (!hidden) {
    this
} else {
    pointerInput(Unit) {
        try {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    when (event.type) {
                        PointerEventType.Exit -> setPointerHidden(false)
                        PointerEventType.Enter, PointerEventType.Move -> setPointerHidden(true)
                        else -> Unit
                    }
                }
            }
        } finally {
            setPointerHidden(false)
        }
    }
}
