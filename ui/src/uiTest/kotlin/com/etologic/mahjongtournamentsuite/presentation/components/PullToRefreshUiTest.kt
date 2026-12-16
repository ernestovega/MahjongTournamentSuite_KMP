package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedScreen
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedTab
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class RefreshRecorder : Telemetry by NoTelemetry {
    val refreshes = mutableListOf<Map<String, Any>>()

    override fun event(name: String, params: Map<String, Any>) {
        if (name == TelemetryEvent.LIST_REFRESHED) refreshes += params
    }
}

/** Pulling a list down from its top loads it again, with the app logo and a progress while it loads. */
@OptIn(ExperimentalTestApi::class)
class PullToRefreshUiTest {
    private val telemetry = RefreshRecorder()

    private fun ComposeUiTest.show(enabled: Boolean = true, pullToRefresh: @Composable () -> PullToRefresh?, inner: @Composable () -> Unit = {}) = setContent {
        CompositionLocalProvider(LocalPullToRefreshEnabled provides enabled, LocalTelemetry provides telemetry) {
            MtsTheme(useDarkTheme = false) {
                TrackedScreen("Tournaments") {
                    TrackedTab("All")
                    AppScaffold(title = "Tournaments", pullToRefresh = pullToRefresh()) {
                        inner()
                        val state = rememberLazyListState()
                        LazyColumn(state = state, modifier = Modifier.fillMaxSize().testTag("list")) {
                            items(40) { Text("Row $it", Modifier.height(48.dp)) }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun aPullFromTheTopLoadsAgainAndShowsTheLogoUntilItEnds() = runComposeUiTest {
        var pulls by mutableIntStateOf(0)
        var refreshing by mutableStateOf(false)
        show(pullToRefresh = {
            PullToRefresh(refreshing) {
                pulls++
                refreshing = true
            }
        })

        onNodeWithTag("list").performTouchInput { swipeDown(startY = top + 10f, endY = bottom, durationMillis = 400) }
        waitForIdle()

        assertEquals(1, pulls)
        onNodeWithTag(PULL_TO_REFRESH_INDICATOR_TAG).assertIsDisplayed()
        val event = telemetry.refreshes.single()
        assertEquals("Tournaments", event[TelemetryParam.SCREEN])
        assertEquals("All", event[TelemetryParam.TAB])

        refreshing = false
        waitForIdle()
        onNodeWithTag(PULL_TO_REFRESH_INDICATOR_TAG).assertDoesNotExist()
    }

    @Test
    fun aSwipeInTheMiddleOfTheListOnlyScrolls() = runComposeUiTest {
        var pulls = 0
        show(pullToRefresh = { PullToRefresh(false) { pulls++ } })

        onNodeWithTag("list").performTouchInput { swipeUp(startY = bottom - 10f, endY = top + 10f, durationMillis = 300) }
        waitForIdle()
        onNodeWithTag("list").performTouchInput { swipeDown(startY = centerY - 50f, endY = centerY + 50f, durationMillis = 300) }
        waitForIdle()

        assertEquals(0, pulls, "The list was not at its top")
        assertTrue(telemetry.refreshes.isEmpty())
    }

    @Test
    fun withoutTouchAPullDoesNothing() = runComposeUiTest {
        var pulls = 0
        show(enabled = false, pullToRefresh = { PullToRefresh(false) { pulls++ } })

        onNodeWithTag("list").performTouchInput { swipeDown(startY = top + 10f, endY = bottom, durationMillis = 400) }
        waitForIdle()

        assertEquals(0, pulls)
        onNodeWithTag(PULL_TO_REFRESH_INDICATOR_TAG).assertDoesNotExist()
    }

    @Test
    fun aPartOfTheScreenWithItsOwnDataTakesThePull() = runComposeUiTest {
        var screenPulls = 0
        var tabPulls = 0
        show(
            pullToRefresh = { PullToRefresh(false) { screenPulls++ } },
            inner = { ProvidePullToRefresh(PullToRefresh(false) { tabPulls++ }) },
        )

        onNodeWithTag("list").performTouchInput { swipeDown(startY = top + 10f, endY = bottom, durationMillis = 400) }
        waitForIdle()

        assertEquals(0, screenPulls)
        assertEquals(1, tabPulls)
    }

    @Test
    fun rememberPullToRefreshShowsTheIndicatorWhileTheLoadRuns() = runComposeUiTest {
        var loads = 0
        val gate = CompletableDeferred<Unit>()
        show(pullToRefresh = {
            rememberPullToRefresh {
                loads++
                gate.await()
            }
        })

        onNodeWithTag("list").performTouchInput { swipeDown(startY = top + 10f, endY = bottom, durationMillis = 400) }
        waitForIdle()
        assertEquals(1, loads)
        onNodeWithTag(PULL_TO_REFRESH_INDICATOR_TAG).assertIsDisplayed()

        onNodeWithTag("list").performTouchInput { swipeDown(startY = top + 10f, endY = bottom, durationMillis = 400) }
        waitForIdle()
        assertEquals(1, loads, "A pull while it loads does not load twice")

        gate.complete(Unit)
        waitForIdle()
        onNodeWithTag(PULL_TO_REFRESH_INDICATOR_TAG).assertDoesNotExist()
    }

    @Test
    fun aSecondPullSoonAfterOnlyShowsTheIndicator() = runComposeUiTest {
        var pulls = 0
        show(pullToRefresh = { PullToRefresh(false) { pulls++ } })

        onNodeWithTag("list").performTouchInput { swipeDown(startY = top + 10f, endY = bottom, durationMillis = 400) }
        waitForIdle()
        onNodeWithTag("list").performTouchInput { swipeDown(startY = top + 10f, endY = bottom, durationMillis = 400) }
        waitForIdle()

        assertEquals(1, pulls, "The second pull came within $PULL_TO_REFRESH_PAUSE")
        assertEquals(1, telemetry.refreshes.size)
    }
}
