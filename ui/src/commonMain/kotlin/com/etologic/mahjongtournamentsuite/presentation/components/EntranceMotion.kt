package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * The entrance of the lists and cards of a screen: when the content of a screen (or of a tab) first shows, its rows and
 * cards rise a little and fade in, one shortly after the other, from the top down. All of it is over in less than half a
 * second, and it only draws: every row can be touched from the first frame, and nothing waits for it.
 *
 * Only the content that shows in the first moments after the first row is animated, so a row that comes into sight
 * while scrolling, the rows of a pull to refresh or the result of a search show at once. It is off when the person
 * asked the device for less motion ([rememberReduceMotion]).
 */
class EntranceAnimations internal constructor(private val enabled: Boolean) {
    private var firstItem: TimeMark? = null
    private var count = 0
    private var watching = false

    /** Set once the first moments are over: the rows composed later show at once. */
    internal var expired = false
        private set

    /** The delay of the next row or card to show, or null when it must show at once. */
    internal fun nextDelayMillis(): Int? {
        if (!enabled || expired) return null
        // A fallback by the clock, for when the frames that close the window stopped (see watchWindow).
        val first = firstItem ?: TimeSource.Monotonic.markNow().also { firstItem = it }
        if (first.elapsedNow() > EntranceLongestWait) {
            expired = true
            return null
        }
        val order = count++
        return order.coerceAtMost(EntranceMaxStaggered) * EntranceStaggerMillis
    }

    /**
     * Counts the time of the first moments in frames of the screen, not in the time of the clock, so a slow first
     * frame does not cut the entrance short. The first row that animates calls it; the window closes after [EntranceWindowMillis].
     */
    internal suspend fun watchWindow() {
        if (watching) return
        watching = true
        try {
            val start = withFrameMillis { it }
            do {
                val now = withFrameMillis { it }
            } while (now - start < EntranceWindowMillis)
            expired = true
        } finally {
            // The row left before the end: the next row that animates watches the window again.
            watching = false
        }
    }
}

/** The entrance of the closest [EntranceScope], or null where nothing animates (inside a card that enters, for example). */
val LocalEntranceAnimations = staticCompositionLocalOf<EntranceAnimations?> { null }

/**
 * Animates the entrance of the rows and cards in [content] (see [EntranceAnimations]). Every screen of the apps has one;
 * a tab adds its own, with the tab as [key], so its rows enter when it opens. A new [key] starts a new entrance.
 */
@Composable
fun EntranceScope(key: Any? = Unit, content: @Composable () -> Unit) {
    val reduceMotion = rememberReduceMotion()
    val animations = remember(key, reduceMotion) { EntranceAnimations(enabled = !reduceMotion) }
    CompositionLocalProvider(LocalEntranceAnimations provides animations, content = content)
}

/** The content does not animate its rows or cards: the content of a card that already enters as a whole. */
@Composable
fun NoEntrance(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalEntranceAnimations provides null, content = content)
}

/**
 * A row or card that enters with the content of its screen: it rises [EntranceOffset] and fades in, after the rows above
 * it. Outside an [EntranceScope], or after the first moments of the screen, it shows at once.
 */
@Composable
fun Modifier.entrance(): Modifier {
    val animations = LocalEntranceAnimations.current
    val delay = remember(animations) { animations?.nextDelayMillis() } ?: return this
    val progress = remember(animations) { Animatable(0f) }
    LaunchedEffect(progress) {
        launch { animations?.watchWindow() }
        progress.animateTo(1f, tween(EntranceDurationMillis, delayMillis = delay, easing = EntranceEasing))
    }
    val offset = with(LocalDensity.current) { EntranceOffset.toPx() }
    return graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * offset
    }
}

/**
 * A row of a lazy list that fades in when it is added to the list (a search, a filter, new data), fades out when it
 * leaves, and slides to its new place when the order changes. The first rows and the rows that come into sight while
 * scrolling do not use it: they enter with [entrance] or show at once. Off with less motion.
 */
@Composable
fun LazyItemScope.listItemMotion(): Modifier {
    if (rememberReduceMotion()) return Modifier
    return Modifier.animateItem(
        fadeInSpec = tween(ListItemFadeMillis, easing = LinearEasing),
        placementSpec = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold),
        fadeOutSpec = tween(ListItemFadeMillis, easing = LinearEasing),
    )
}

/**
 * A row of a lazy list that fades in and out with the list: see [listItemMotion]. Its content goes in a column, as in
 * the item of a lazy list itself, so a row and its divider stay one under the other.
 */
@Composable
fun LazyItemScope.ListItemMotion(content: @Composable () -> Unit) {
    Column(listItemMotion()) { content() }
}

private const val ListItemFadeMillis = 180

/**
 * The change between two screens: the old one fades out quickly and the new one fades in while it grows a little,
 * the "fade through" of Material. 0.3 s in all, much less than the 0.7 s of the navigation by default.
 */
object ScreenTransitions {
    val enter: EnterTransition =
        fadeIn(tween(ScreenEnterMillis, delayMillis = ScreenExitMillis, easing = LinearEasing)) +
            scaleIn(tween(ScreenEnterMillis, delayMillis = ScreenExitMillis, easing = EntranceEasing), initialScale = 0.97f)
    val exit: ExitTransition = fadeOut(tween(ScreenExitMillis, easing = LinearEasing))
}

private const val ScreenExitMillis = 90
private const val ScreenEnterMillis = 210

/** The rows that come into sight later than this after the first one show at once. */
private const val EntranceWindowMillis = 400L

/** After this long since the first row, by the clock, no row enters any more, even if the window was not closed by frames. */
private val EntranceLongestWait = 2.seconds
private const val EntranceDurationMillis = 260
private const val EntranceStaggerMillis = 30

/** From this row on they all enter together: the last one ends within 0.5 s. */
private const val EntranceMaxStaggered = 8
private val EntranceOffset = 16.dp

/** Starts quickly and settles softly: the emphasized deceleration of Material. */
private val EntranceEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
