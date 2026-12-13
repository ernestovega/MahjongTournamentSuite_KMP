@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test

/**
 * The calendars and the clock of the form of a new tournament: the days of the tournament, and the date and the start
 * time of a round, chosen with the pickers instead of typed.
 */
class TournamentPickersTest : AdminE2eTest() {
    private val today = kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

    private fun openForm() {
        start(E2eAccounts.ADMIN, ready = "New tournament")
        c.clickButton("New tournament")
        c.waitForText("Creates rounds, tables, and players automatically.")
    }

    /** The name of a day in the calendar: "Saturday, 5 December 2026". */
    private fun dayLabel(date: kotlinx.datetime.LocalDate): String {
        fun String.title() = lowercase().replaceFirstChar { it.uppercase() }
        return "${date.dayOfWeek.name.title()}, ${date.day} ${date.month.name.title()} ${date.year}"
    }

    private fun ddMmYyyy(date: kotlinx.datetime.LocalDate) = "${date.day.toString().padStart(2, '0')}/${date.month.ordinal.plus(1).toString().padStart(2, '0')}/${date.year}"

    /** Opens the calendar of the dates. A press that the screen takes while it settles is pressed again. */
    private fun openCalendar(dayInIt: String) {
        repeat(3) {
            c.clickButton("Choose start date")
            val shown = runCatching {
                c.waitUntil(timeoutMillis = 10_000) { c.onAllNodes(hasText(dayInIt, substring = true)).fetchSemanticsNodes().isNotEmpty() }
            }.isSuccess
            if (shown) return
        }
    }

    private fun clickDay(label: String) {
        c.scrollListTo(label, substring = true)
        c.onAllNodes(hasText(label, substring = true) and hasClickAction()).onFirst().performClick()
    }

    private fun fieldHolds(title: String, text: String) = c.waitUntil(timeoutMillis = 10_000) { c.onAllNodes(hasSetTextAction() and hasText(title) and hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun theCalendarOfTheTournamentFillsBothDays() = e2e {
        openForm()
        val tomorrow = today.plus(DatePeriod(days = 1))
        openCalendar(dayLabel(today))
        clickDay(dayLabel(today))
        clickDay(dayLabel(tomorrow))
        c.clickLastButton("OK")
        fieldHolds("From", ddMmYyyy(today))
        fieldHolds("To", ddMmYyyy(tomorrow))
    }

    @Test
    fun cancelOfTheCalendarKeepsTheDays() = e2e {
        openForm()
        // A new tournament starts and ends today until the organizer chooses.
        fieldHolds("From", ddMmYyyy(today))
        val later = today.plus(DatePeriod(days = 2))
        openCalendar(dayLabel(today))
        clickDay(dayLabel(later))
        c.clickLastButton("Cancel")
        c.waitForNoText(dayLabel(later), substring = true)
        fieldHolds("From", ddMmYyyy(today))
        fieldHolds("To", ddMmYyyy(today))
    }

    @Test
    fun theDateAndTheTimeOfARoundComeFromThePickers() = e2e {
        openForm()
        c.field("Rounds").performTextReplacementText("1")
        c.waitForText("Round 1")
        c.scrollListTo("Choose round 1 date")
        c.clickButton("Choose round 1 date")
        // A day in the calendar is chosen at once.
        clickDay("Today, ")
        fieldHolds("Date", ddMmYyyy(today))
        c.clickButton("Choose round 1 start time")
        c.waitForText("Select time")
        c.clickLastButton("14 hours")
        c.clickLastButton("OK")
        fieldHolds("Start", "14:")
    }
}
