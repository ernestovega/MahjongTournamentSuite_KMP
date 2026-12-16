package com.etologic.mahjongtournamentsuite.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DatePeriodTest {
    @Test
    fun aYearAndAMonthAreRangesOfDays() {
        assertEquals("2026-01-01" to "2026-12-31", DatePeriod.Year(2026).let { it.from to it.to })
        assertEquals("2026-03-01" to "2026-03-31", DatePeriod.Month(2026, 3).let { it.from to it.to })
        assertEquals("2026-04-30", DatePeriod.Month(2026, 4).to)
        assertEquals("2024-02-29", DatePeriod.Month(2024, 2).to)
        assertEquals("2025-02-28", DatePeriod.Month(2025, 2).to)
        assertEquals("1900-02-28", DatePeriod.Month(1900, 2).to)
        assertEquals("2000-02-29", DatePeriod.Month(2000, 2).to)
    }

    @Test
    fun aPeriodKeepsTheDaysBetweenItsEnds() {
        val march = DatePeriod.Month(2026, 3)
        assertTrue(march.keeps("2026-03-01"))
        assertTrue(march.keeps("2026-03-31"))
        assertFalse(march.keeps("2026-04-01"))
        assertFalse(march.keeps("2026-02-28"))
        assertFalse(march.keeps(null))
        assertFalse(march.keeps("2026"))
        val from = DatePeriod.Dates("2026-03-10", null)
        assertTrue(from.keeps("2030-01-01"))
        assertFalse(from.keeps("2026-03-09"))
        val until = DatePeriod.Dates(null, "2026-03-10")
        assertTrue(until.keeps("2001-01-01"))
        assertFalse(until.keeps("2026-03-11"))
        // Without ends every date passes, also a missing one.
        assertTrue(DatePeriod.Dates(null, null).keeps(null))
    }

    @Test
    fun everyPeriodGoesToATextAndBack() {
        listOf(DatePeriod.Year(2026), DatePeriod.Month(2025, 11), DatePeriod.Dates("2026-01-02", "2026-02-03"), DatePeriod.Dates("2026-01-02", null), DatePeriod.Dates(null, "2026-02-03"))
            .forEach { assertEquals(it, DatePeriod.decode(it.encode())) }
        assertEquals("m2025-03", DatePeriod.Month(2025, 3).encode())
        // A bare year from before the months and the dates.
        assertEquals(DatePeriod.Year(2024), DatePeriod.decode("2024"))
        assertNull(DatePeriod.decode(""))
        assertNull(DatePeriod.decode(null))
        assertNull(DatePeriod.decode("x"))
        assertNull(DatePeriod.decode("m2025-13"))
        assertNull(DatePeriod.decode("yabc"))
        assertNull(DatePeriod.decode("d_"))
    }

    @Test
    fun datesAndYearsBuildTheRightPeriod() {
        assertNull(DatePeriod.dates(null, null))
        assertEquals(DatePeriod.Dates("2026-01-01", "2026-02-01"), DatePeriod.dates("2026-02-01", "2026-01-01"))
        assertEquals(DatePeriod.Year(2025), DatePeriod.years(2025, 2025))
        assertEquals(DatePeriod.Dates("2024-01-01", "2025-12-31"), DatePeriod.years(2024, 2025))
        assertEquals(DatePeriod.Dates("2024-01-01", null), DatePeriod.years(2024, null))
        assertNull(DatePeriod.years(null, null))
        assertNull(DatePeriod.Dates(null, null).normalized())
        assertEquals(DatePeriod.Year(1), DatePeriod.Year(1).normalized())
    }

    @Test
    fun theYearAndMonthOfADate() {
        assertEquals(2026 to 3, isoYearMonth("2026-03-14"))
        assertNull(isoYearMonth("2026"))
        assertNull(isoYearMonth("2026-13-01"))
        assertNull(isoYearMonth(null))
    }
}
