package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/**
 * Scrolls a sideways row once for each [key] so that [end], the end of the current item in pixels from the start of
 * the content, is the end of the view: the rounds before it show on its left and the empty ones after it stay out of
 * sight, still a swipe away (Ernesto, 15-dic-2026). When everything up to [end] fits, the row stays at its start.
 * A null [end] waits for the item to be placed. Only the first placement scrolls, so a later scroll of the user stays.
 * The fading edge ([MtsFadingEdgeLength]) goes past the item, so the item shows whole and only the next one fades.
 */
@Composable
fun ScrollEndAt(scroll: ScrollState, key: Any?, end: () -> Int?) {
    val readEnd by rememberUpdatedState(end)
    val fade = with(LocalDensity.current) { MtsFadingEdgeLength.roundToPx() }
    LaunchedEffect(scroll, key) {
        val target = snapshotFlow {
            val viewport = scroll.viewportSize
            readEnd()?.takeIf { viewport > 0 }?.let { it + fade - viewport }
        }.filterNotNull().first()
        scroll.scrollTo(target.coerceIn(0, scroll.maxValue))
    }
}
