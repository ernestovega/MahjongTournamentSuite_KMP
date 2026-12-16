package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.DatePeriod
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryDatePeriod
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedScreen
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

private class FiltersRecorder : Telemetry by NoTelemetry {
    val applied = mutableListOf<Map<String, Any>>()

    override fun event(name: String, params: Map<String, Any>) {
        if (name == TelemetryEvent.FILTERS_APPLIED) applied += params
    }
}

/** The common date filter (Ernesto, 16-dic-2026): every date, a year, a month or between two dates. */
@OptIn(ExperimentalTestApi::class)
class DatePeriodFilterUiTest {
    private val dates = listOf("2026-05-16", "2026-03-07", "2025-10-04", null)
    private var period by mutableStateOf<DatePeriod?>(null)

    private fun ComposeUiTest.fields() = setContent {
        MtsTheme(useDarkTheme = false) {
            FieldTitlesAbove { DatePeriodFields(period, { period = it }, dates) }
        }
    }

    private fun ComposeUiTest.choose(tag: String, option: String) {
        onNodeWithTag(tag).performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText(option)).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText(option)).onLast().performClick()
        waitForIdle()
    }

    @Test
    fun aYearStartsOnTheNewestAndOffersOnlyTheYearsOfTheTournaments() = runComposeUiTest {
        fields()
        choose(DATE_PERIOD_KIND_TAG, "A year")
        assertEquals(DatePeriod.Year(2026), period)
        choose(DATE_PERIOD_YEAR_TAG, "2025")
        assertEquals(DatePeriod.Year(2025), period)
        // A month starts on the newest month of the chosen year.
        choose(DATE_PERIOD_KIND_TAG, "A month")
        assertEquals(DatePeriod.Month(2025, 10), period)
        choose(DATE_PERIOD_MONTH_TAG, "March 2026")
        assertEquals(DatePeriod.Month(2026, 3), period)
        // Between dates starts from the days of the month, and every date again clears it.
        choose(DATE_PERIOD_KIND_TAG, "Between dates")
        assertEquals(DatePeriod.Dates("2026-03-01", "2026-03-31"), period)
        onNodeWithTag(DATE_PERIOD_FROM_TAG).assertExists()
        choose(DATE_PERIOD_KIND_TAG, "All dates")
        assertEquals(null, period)
    }

    @Test
    fun theButtonOpensTheDialogAndApplyCountsHowTheDatesWereChosen() = runComposeUiTest {
        val telemetry = FiltersRecorder()
        var chosen by mutableStateOf<DatePeriod?>(null)
        setContent {
            CompositionLocalProvider(LocalTelemetry provides telemetry) {
                MtsTheme(useDarkTheme = false) {
                    TrackedScreen("Statistics") { DatePeriodButton(chosen, { chosen = it }, dates) }
                }
            }
        }
        onNodeWithText("All dates").performClick()
        waitForIdle()
        onNodeWithText("Filter by date").assertExists()
        choose(DATE_PERIOD_KIND_TAG, "A month")
        onNodeWithText("Apply").performScrollTo().performClick()
        waitForIdle()
        assertEquals(DatePeriod.Month(2026, 5), chosen)
        onNodeWithTag(DATE_PERIOD_BUTTON_TAG).assertTextContains("May 2026", substring = true)
        assertEquals(
            listOf(mapOf<String, Any>(TelemetryParam.DIALOG to "DatePeriod", TelemetryParam.KIND to TelemetryDatePeriod.MONTH, TelemetryParam.SCREEN to "Statistics")),
            telemetry.applied,
        )
    }

    @Test
    fun theStatisticsFiltersCountTheirDates() = runComposeUiTest {
        val telemetry = FiltersRecorder()
        val tournaments = listOf(Tournament(id = "a", name = "Madrid Open", isTeams = false, numPlayers = 16, numRounds = 4, eventStartDate = "2026-05-16"))
        setContent {
            CompositionLocalProvider(LocalTelemetry provides telemetry) {
                MtsTheme(useDarkTheme = false) {
                    StatisticsFiltersDialog(StatisticsFilters(period = DatePeriod.Dates("2026-01-01", null)), emptyList(), tournaments, onApply = {}, onDismiss = {})
                }
            }
        }
        onNodeWithText("Apply").performScrollTo().performClick()
        waitForIdle()
        assertEquals(listOf<Any?>(TelemetryDatePeriod.DATES), telemetry.applied.map { it[TelemetryParam.KIND] })
        assertEquals(listOf<Any?>("StatisticsFilters"), telemetry.applied.map { it[TelemetryParam.DIALOG] })
    }
}
