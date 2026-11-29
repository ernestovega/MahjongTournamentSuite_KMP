package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsLayout
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsWindowWidth
import kotlinx.coroutines.launch

/**
 * True when the window is as narrow as a phone. The screens then show lists of cards instead of wide tables,
 * stack the panels and use smaller margins. An app turns it on with [ProvideCompactLayout]; it is false otherwise.
 */
val LocalCompactLayout = compositionLocalOf { false }

/** Windows narrower than this use the compact layout: the start of the Medium window width of the design system. */
val CompactLayoutMaxWidth = MtsWindowWidth.MEDIUM_MIN_DP.dp

/** The side margin of a screen in the compact layout. */
val CompactScreenSidePadding = MtsLayout.forWidth(MtsWindowWidth.Compact).screenGutter

/**
 * The layout tokens of the screens of this app: the compact ones when the app uses the compact layout
 * ([LocalCompactLayout]), else the wide ones. An app that does not provide the compact layout always gets the wide ones.
 */
val screenLayout: MtsLayout
    @Composable get() = MtsLayout.forWidth(if (LocalCompactLayout.current) MtsWindowWidth.Compact else MtsWindowWidth.Expanded)

/** Gives [LocalCompactLayout] to [content] from the width of the window. */
@Composable
fun ProvideCompactLayout(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalCompactLayout provides (maxWidth < CompactLayoutMaxWidth)) { content() }
    }
}

/** The scroll state of a [ScreenColumn] and the top of its viewport in the window. A section uses them to stick or to scroll. */
class ScreenScroll(val state: ScrollState) {
    var viewportTop by mutableFloatStateOf(0f)

    /**
     * Where a header that the content keeps stuck at the top ends, in pixels from the top of the viewport, or 0. The
     * top shadow of the screen goes under it, where the content goes out of sight. The content that sticks the header
     * sets it (and puts it back when it leaves); it is read while drawing, so it can read the scroll and sizes.
     */
    var pinnedHeaderEnd: () -> Float = { 0f }
}

/** The [ScreenScroll] of the closest scrolling [ScreenColumn]. Null when the screen does not scroll. */
val LocalScreenScroll = compositionLocalOf<ScreenScroll?> { null }

/**
 * Scrolls [state] to the top when [key] changes, for example when the screen shows another player.
 * The first value does nothing, so a scroll position restored after a page refresh stays.
 */
@Composable
fun ResetScrollOnChange(state: ScrollState?, key: Any?) {
    var previous by remember { mutableStateOf(key) }
    LaunchedEffect(key) {
        if (previous != key) {
            previous = key
            state?.scrollTo(0)
        }
    }
}

/**
 * The bottom space that the floating buttons over a screen need, so the end of a list can scroll above them and nothing
 * stays hidden under a button. An app provides it while a floating button covers its screens; a scrolling [ScreenColumn]
 * and every list add it after their last item. It is 0 when no floating button shows.
 */
val LocalFabClearance = compositionLocalOf { 0.dp }

/** The space between the content and the two edges of a [ScreenColumn]. A [FullBleedRow] uses it to reach the edges. */
class ScreenBleed(val start: Dp, val end: Dp)

val LocalScreenBleed = compositionLocalOf { ScreenBleed(0.dp, 0.dp) }

/**
 * Makes a list that takes the whole width of a [ScreenColumn] reach both edges of the screen, through its side margins,
 * so its fading edges take the whole width. Give the list [screenListPadding] as its content padding, so the items
 * keep the margins of the design. A list narrower than the screen does not need it.
 */
@Composable
fun Modifier.screenFullBleed(): Modifier {
    val bleed = LocalScreenBleed.current
    return bleedHorizontally(bleed.start, bleed.end)
}

/** The content padding of a list with [screenFullBleed]: the side margins of the screen, inside the list. */
@Composable
fun screenListPadding(top: Dp = 0.dp, bottom: Dp = 0.dp): PaddingValues {
    val bleed = LocalScreenBleed.current
    return PaddingValues(start = bleed.start, top = top, end = bleed.end, bottom = bottom)
}

/**
 * A row that scrolls sideways and reaches both edges of the [ScreenColumn].
 * At the start, the first item lines up with the content. When the row scrolls, the items leave through the screen edge.
 * The mouse wheel scrolls the row without the Shift key.
 */
@Composable
fun FullBleedRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    content: @Composable RowScope.() -> Unit,
) {
    val bleed = LocalScreenBleed.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val startPx = with(density) { bleed.start.roundToPx() }
    val endPx = with(density) { bleed.end.roundToPx() }
    Row(
        modifier = modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(
                    constraints.copy(minWidth = 0, maxWidth = constraints.maxWidth + startPx + endPx),
                )
                layout(constraints.maxWidth, placeable.height) { placeable.place(-startPx, 0) }
            }
            .pointerInput(scrollState) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type != PointerEventType.Scroll) continue
                        val delta = event.changes.fold(Offset.Zero) { sum, change -> sum + change.scrollDelta }
                        if (delta.x != 0f || delta.y == 0f) continue
                        val canScroll = if (delta.y > 0f) scrollState.canScrollForward else scrollState.canScrollBackward
                        if (!canScroll) continue
                        scope.launch { scrollState.scrollBy(delta.y * WheelStepPx * density.density) }
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .scrollIndicators(scrollState, Orientation.Horizontal)
            .horizontalScroll(scrollState)
            .padding(start = bleed.start, end = bleed.end),
        horizontalArrangement = horizontalArrangement,
        content = content,
    )
}

private const val WheelStepPx = 24f

@Composable
fun ScreenColumn(
    modifier: Modifier = Modifier,
    maxWidth: Dp = MtsTheme.contentWidth.screen,
    contentPadding: PaddingValues = PaddingValues(MtsTheme.spacing.xl),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(MtsTheme.spacing.sm),
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    scrollable: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
    ) {
        val scrollState = rememberPersistentScrollState("screen")
        val layoutDirection = LocalLayoutDirection.current
        // A phone keeps the margins small, so the content has room.
        val gutter = screenLayout.screenGutter
        // A scrolling column ends above the floating buttons, so they never cover its last content.
        val fabClearance = if (scrollable) LocalFabClearance.current else 0.dp
        val contentPadding = if (LocalCompactLayout.current) {
            PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection).coerceAtMost(gutter),
                top = contentPadding.calculateTopPadding().coerceAtMost(gutter),
                end = contentPadding.calculateEndPadding(layoutDirection).coerceAtMost(gutter),
                bottom = contentPadding.calculateBottomPadding() + fabClearance,
            )
        } else {
            PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection),
                top = contentPadding.calculateTopPadding(),
                end = contentPadding.calculateEndPadding(layoutDirection),
                bottom = contentPadding.calculateBottomPadding() + fabClearance,
            )
        }
        // The column fills the width. The side space keeps the content inside maxWidth and lets a full-bleed row use it.
        val sideSpace = ((this.maxWidth - maxWidth) / 2).coerceAtLeast(0.dp)
        val sidePadding = PaddingValues(
            start = contentPadding.calculateStartPadding(layoutDirection) + sideSpace,
            top = contentPadding.calculateTopPadding(),
            end = contentPadding.calculateEndPadding(layoutDirection) + sideSpace,
            bottom = contentPadding.calculateBottomPadding(),
        )
        val bleed = ScreenBleed(
            start = contentPadding.calculateStartPadding(layoutDirection) + sideSpace,
            end = contentPadding.calculateEndPadding(layoutDirection) + sideSpace,
        )
        val screenScroll = remember(scrollState) { ScreenScroll(scrollState) }
        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(
                LocalScreenScroll provides if (scrollable) screenScroll else null,
                LocalScreenBleed provides bleed,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .align(Alignment.TopCenter)
                        .onGloballyPositioned { screenScroll.viewportTop = it.positionInRoot().y }
                        .then(
                            // The margins scroll with the content: it goes under the top bar without a gap, and out of
                            // sight at the edges of the window, where its shadows take the whole width. The scrollbar
                            // goes on the edge of the screen, over the side margin, so both margins stay equal.
                            if (scrollable) {
                                Modifier
                                    .scrollIndicators(scrollState, scrollbar = MtsScrollbar.Overlay, pinnedStart = { screenScroll.pinnedHeaderEnd() })
                                    .verticalScroll(scrollState)
                                    .padding(sidePadding)
                            } else {
                                Modifier.padding(sidePadding)
                            },
                        ),
                    verticalArrangement = verticalArrangement,
                    horizontalAlignment = horizontalAlignment,
                    content = content,
                )
            }
        }
    }
}

@Preview(device = Devices.DESKTOP)
@Composable
private fun ScreenColumnPreview() {
    MtsTheme(useDarkTheme = false) {
        ScreenColumn(
            maxWidth = 700.dp,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard(title = "One") { Text("First item") }
            SectionCard(title = "Two") { Text("Second item") }
        }
    }
}
