package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberRefreshTracking
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * What a list does when the person pulls it down from its top: [onRefresh] loads it again from the server, and
 * [isRefreshing] stays true until that load ends. Pass it to [AppScaffold], which adds the gesture to the whole content.
 */
@Immutable
class PullToRefresh(val isRefreshing: Boolean, val onRefresh: () -> Unit)

/**
 * Whether pulling a list loads it again. By default only where the lists move with a finger (see
 * [pullToRefreshByTouch]). The UI tests turn it on to pull on the desktop.
 */
val LocalPullToRefreshEnabled = staticCompositionLocalOf { pullToRefreshByTouch }

/**
 * The pull to refresh of a part of the screen that loads by itself, such as a tab with its own data. While that part
 * is on screen, a pull loads it and not the rest of the screen. When several parts provide one, the last one that came
 * on screen wins, which is the innermost one, such as the open tab. [AppScaffold] provides where it goes.
 */
@Composable
fun ProvidePullToRefresh(pullToRefresh: PullToRefresh) {
    val slot = LocalPullToRefreshSlot.current ?: return
    val entry = remember { PullToRefreshEntry() }
    SideEffect { entry.value = pullToRefresh }
    DisposableEffect(slot, entry) {
        slot.entries.add(entry)
        onDispose { slot.entries.remove(entry) }
    }
}

/** Where [ProvidePullToRefresh] puts the pull to refresh of the parts of the screen, in the order they came on screen. */
@Stable
internal class PullToRefreshSlot {
    val entries = mutableStateListOf<PullToRefreshEntry>()
    val inner: PullToRefresh? get() = entries.lastOrNull { it.value != null }?.value

    /** When the screen last loaded with a pull, for [PULL_TO_REFRESH_PAUSE]. */
    var lastPull: TimeSource.Monotonic.ValueTimeMark? = null
}

@Stable
internal class PullToRefreshEntry {
    var value by mutableStateOf<PullToRefresh?>(null)
}

internal val LocalPullToRefreshSlot = staticCompositionLocalOf<PullToRefreshSlot?> { null }

/** The test tag of the indicator that comes down while the list is pulled and stays while it loads. */
const val PULL_TO_REFRESH_INDICATOR_TAG = "pull-to-refresh-indicator"

/**
 * A pull that runs [load]: the indicator shows until [load] returns. A second pull while it runs does nothing.
 * For the screens that load with one suspend call. The screens that check for changes on a timer start their next
 * check at once instead (see the player app).
 */
@Composable
fun rememberPullToRefresh(load: suspend () -> Unit): PullToRefresh {
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }
    val currentLoad by rememberUpdatedState(load)
    return PullToRefresh(refreshing) {
        if (!refreshing) {
            refreshing = true
            scope.launch {
                try {
                    currentLoad()
                } finally {
                    refreshing = false
                }
            }
        }
    }
}

/**
 * The content of a screen with the pull to refresh of [pullToRefresh]. Without it, or where the lists do not move
 * with a finger, it shows [content] as it is. The indicator is the app logo with the progress below it, like every
 * load of the apps, and it comes down from the top edge of the content, under the top bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PullToRefreshArea(
    pullToRefresh: PullToRefresh?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // The slot of the screen (see TrackedScreen), so the data loaded above the scaffold can take the pull too.
    val outer = LocalPullToRefreshSlot.current
    val slot = outer ?: remember { PullToRefreshSlot() }
    // Always the same layout, with or without the gesture, so the content keeps its state when a tab adds its own.
    val shown = (slot.inner ?: pullToRefresh)?.takeIf { LocalPullToRefreshEnabled.current }
    val state = rememberPullToRefreshState()
    val trackRefresh = rememberRefreshTracking()
    // A pull soon after the last one only shows the indicator for a moment: every pull reads everything from the
    // server, and a room of players pulling again and again must not overload it (Ernesto, 2026-11-29).
    var resting by remember { mutableStateOf(false) }
    LaunchedEffect(resting) {
        if (resting) {
            delay(RESTING_PULL_MILLIS)
            resting = false
        }
    }
    val isRefreshing = shown?.isRefreshing == true || resting
    Box(
        modifier.pullToRefresh(
            isRefreshing = isRefreshing,
            state = state,
            enabled = enabled && shown != null,
            onRefresh = {
                val last = slot.lastPull
                when {
                    shown == null -> Unit
                    last != null && last.elapsedNow() < PULL_TO_REFRESH_PAUSE -> resting = true
                    else -> {
                        slot.lastPull = TimeSource.Monotonic.markNow()
                        trackRefresh()
                        shown.onRefresh()
                    }
                }
            },
        ),
    ) {
        CompositionLocalProvider(LocalPullToRefreshSlot provides slot, content = content)
        if (shown != null) {
            // Its own layer, clipped to the content, so the indicator never covers the top bar while it comes down.
            Box(Modifier.matchParentSize().clipToBounds()) {
                PullToRefreshIndicator(state, isRefreshing, Modifier.align(Alignment.TopCenter))
            }
        }
    }
}

/** The app logo with a progress below it. While pulled, the progress fills up to the point where releasing loads. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PullToRefreshIndicator(state: PullToRefreshState, isRefreshing: Boolean, modifier: Modifier) {
    val fraction = state.distanceFraction
    if (fraction <= 0f && !isRefreshing) return
    Surface(
        modifier = modifier
            .testTag(PULL_TO_REFRESH_INDICATOR_TAG)
            .graphicsLayer {
                val threshold = PullToRefreshDefaults.PositionalThreshold.toPx()
                // From above the top edge down to the threshold, and a bit further while the pull goes on.
                translationY = fraction * threshold - size.height + IndicatorRestingGap.toPx() * fraction.coerceAtMost(1f)
                alpha = (fraction * 2f).coerceIn(0f, 1f)
            },
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier.padding(MtsTheme.spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
        ) {
            AppLogo(size = 32.dp)
            if (isRefreshing) {
                CircularProgressIndicator(modifier = Modifier.size(IndicatorProgressSize), strokeWidth = 2.dp)
            } else {
                CircularProgressIndicator(
                    progress = { fraction.coerceIn(0f, 1f) },
                    modifier = Modifier.size(IndicatorProgressSize),
                    strokeWidth = 2.dp,
                )
            }
        }
    }
}

private val IndicatorProgressSize = 20.dp

/** The least time between two pulls that load a screen. A pull sooner only shows the indicator. */
val PULL_TO_REFRESH_PAUSE: Duration = 10.seconds

/** How long the indicator stays after a pull within [PULL_TO_REFRESH_PAUSE]. */
private const val RESTING_PULL_MILLIS = 600L

/** The space between the top edge of the content and the indicator while it loads. */
private val IndicatorRestingGap = 12.dp
