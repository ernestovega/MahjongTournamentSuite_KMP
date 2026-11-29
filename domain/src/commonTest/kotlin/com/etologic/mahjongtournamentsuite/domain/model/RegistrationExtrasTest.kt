package com.etologic.mahjongtournamentsuite.domain.model

import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra.Companion.NO
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra.Companion.YES
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RegistrationExtrasTest {
    private val lunch = RegistrationExtra(
        id = "lunch",
        title = "Lunch",
        type = RegistrationExtraType.YES_NO,
        options = RegistrationExtra.yesNoOptions(noCents = -1500),
        defaultOptionIds = listOf(YES),
        required = true,
    )
    private val dinner = RegistrationExtra(id = "dinner", title = "Dinner", type = RegistrationExtraType.YES_NO, options = RegistrationExtra.yesNoOptions(yesCents = 3500))
    private val menu = RegistrationExtra(
        id = "menu",
        title = "Menu",
        type = RegistrationExtraType.ONE,
        options = listOf(RegistrationExtraOption("meat", "Meat"), RegistrationExtraOption("fish", "Fish")),
        required = true,
        dependsOn = "dinner",
    )
    private val days = RegistrationExtra(
        id = "days",
        title = "Days",
        type = RegistrationExtraType.MANY,
        options = listOf(RegistrationExtraOption("sat", "Saturday", 1000), RegistrationExtraOption("sun", "Sunday", 1000)),
        changeUntil = "2027-04-10",
    )
    private val arrival = RegistrationExtra(id = "arrival", title = "Arrival", type = RegistrationExtraType.TEXT)
    private val fields = listOf(lunch, dinner, menu, days, arrival)

    private fun answer(vararg ids: String) = RegistrationExtraAnswer(optionIds = ids.toList())

    @Test
    fun aQuestionThatDependsOnANoOrOnNothingIsHidden() {
        assertEquals(listOf("lunch", "dinner", "days", "arrival"), RegistrationExtras.visible(fields, emptyMap()).map { it.id })
        assertEquals(listOf("lunch", "dinner", "days", "arrival"), RegistrationExtras.visible(fields, mapOf("dinner" to answer(NO))).map { it.id })
        assertEquals(listOf("lunch", "dinner", "menu", "days", "arrival"), RegistrationExtras.visible(fields, mapOf("dinner" to answer(YES))).map { it.id })
        // A parent that comes later does not count: the question stays hidden.
        val backwards = listOf(menu, dinner)
        assertEquals(listOf("dinner"), RegistrationExtras.visible(backwards, mapOf("dinner" to answer(YES))).map { it.id })
    }

    @Test
    fun theFormStartsWithTheMarkedOptions() {
        assertEquals(mapOf("lunch" to answer(YES)), RegistrationExtras.defaults(fields))
    }

    @Test
    fun cleanKeepsOnlyTheVisibleAnswersWithoutTheEmptyOnes() {
        val answers = mapOf(
            "lunch" to answer(YES),
            "dinner" to answer(NO),
            "menu" to answer("fish"),
            "days" to answer(),
            "arrival" to RegistrationExtraAnswer(text = "  At 19:00 "),
        )
        assertEquals(
            mapOf("lunch" to answer(YES), "dinner" to answer(NO), "arrival" to RegistrationExtraAnswer(text = "At 19:00")),
            RegistrationExtras.clean(fields, answers),
        )
    }

    @Test
    fun theFirstMissingIsTheFirstVisibleRequiredQuestionWithoutAnAnswer() {
        assertEquals(lunch, RegistrationExtras.firstMissing(fields, emptyMap()))
        assertNull(RegistrationExtras.firstMissing(fields, mapOf("lunch" to answer(NO))))
        assertEquals(menu, RegistrationExtras.firstMissing(fields, mapOf("lunch" to answer(NO), "dinner" to answer(YES))))
        assertNull(RegistrationExtras.firstMissing(fields, mapOf("lunch" to answer(NO), "dinner" to answer(YES), "menu" to answer("meat"))))
    }

    @Test
    fun theTotalAddsTheFeeAndThePricesOfTheVisibleMarkedOptions() {
        val answers = mapOf("lunch" to answer(NO), "dinner" to answer(YES), "days" to answer("sat", "sun"))
        assertEquals(6000 - 1500 + 3500 + 2000L, RegistrationExtras.totalCents(6000, fields, answers))
        assertEquals(6000L, RegistrationExtras.totalCents(6000, fields, emptyMap()))
        // Without a fee, the prices alone make a total; without both, there is none.
        assertEquals(3500L, RegistrationExtras.totalCents(null, fields, mapOf("dinner" to answer(YES))))
        assertNull(RegistrationExtras.totalCents(null, fields, mapOf("lunch" to answer(YES))))
        // The answer of a hidden question does not count.
        val hiddenPrice = listOf(dinner, menu.copy(options = listOf(RegistrationExtraOption("fish", "Fish", 500))))
        assertNull(RegistrationExtras.totalCents(null, hiddenPrice, mapOf("dinner" to answer(NO), "menu" to answer("fish"))))
    }

    @Test
    fun anOptionLocksOnItsLastDayOrWhenTheTournamentStarts() {
        assertFalse(RegistrationExtras.isLocked(days, "2027-04-10", "2027-04-24"))
        assertTrue(RegistrationExtras.isLocked(days, "2027-04-11", "2027-04-24"))
        assertFalse(RegistrationExtras.isLocked(lunch, "2027-04-23", "2027-04-24"))
        assertTrue(RegistrationExtras.isLocked(lunch, "2027-04-24", "2027-04-24"))
        assertFalse(RegistrationExtras.isLocked(lunch, "2030-01-01", null))
        assertFalse(RegistrationExtras.isLocked(lunch, "2030-01-01", ""))
    }

    @Test
    fun hasAnyNeedsAFeeOrAnOption() {
        assertFalse(RegistrationExtras.hasAny(null))
        assertFalse(RegistrationExtras.hasAny(RegistrationSettings()))
        assertTrue(RegistrationExtras.hasAny(RegistrationSettings(feeCents = 0)))
        assertTrue(RegistrationExtras.hasAny(RegistrationSettings(extras = listOf(arrival))))
    }

    @Test
    fun theCountsTakeOnlyThePeopleWhoSeeTheQuestion() {
        val people = listOf(
            mapOf("dinner" to answer(YES), "menu" to answer("fish"), "arrival" to RegistrationExtraAnswer(text = "Friday")),
            mapOf("dinner" to answer(YES), "menu" to answer("meat")),
            mapOf("dinner" to answer(NO), "menu" to answer("fish"), "arrival" to RegistrationExtraAnswer(text = " ")),
        )
        assertEquals(listOf("meat" to 1, "fish" to 1), RegistrationExtras.counts(menu, fields, people))
        assertEquals(listOf(YES to 2, NO to 1), RegistrationExtras.counts(dinner, fields, people))
        assertEquals(listOf("" to 1), RegistrationExtras.counts(arrival, fields, people))
    }

    @Test
    fun anOptionIsFoundByItsId() {
        assertEquals("Fish", menu.option("fish")?.label)
        assertNull(menu.option("tofu"))
        assertTrue(RegistrationExtraAnswer().isEmpty)
        assertTrue(RegistrationExtraAnswer(text = "  ").isEmpty)
        assertFalse(answer(YES).isEmpty)
    }

    @Test
    fun moneyReadsAsThePeopleWriteIt() {
        assertEquals("60 €", formatMoney(6000, "EUR"))
        assertEquals("12,50 €", formatMoney(1250, "EUR"))
        assertEquals("12.05 €", formatMoney(1205, "EUR", '.'))
        assertEquals("−15 €", formatMoney(-1500, "EUR"))
        assertEquals("£60", formatMoney(6000, "GBP"))
        assertEquals("$60", formatMoney(6000, "USD"))
        assertEquals("¥60", formatMoney(6000, "JPY"))
        assertEquals("¥60", formatMoney(6000, "CNY"))
        assertEquals("60 CHF", formatMoney(6000, "CHF"))
        assertEquals("+ 35 €", formatPriceChange(3500, "EUR"))
        assertEquals("− 15 €", formatPriceChange(-1500, "EUR"))
        assertEquals("", formatPriceChange(0, "EUR"))
    }

    @Test
    fun aTypedAmountTurnsIntoCentsAndBack() {
        assertEquals(6000L, parseMoneyCents("60"))
        assertEquals(1250L, parseMoneyCents("12,5"))
        assertEquals(1250L, parseMoneyCents(" 12.50 "))
        assertEquals(-1500L, parseMoneyCents("-15"))
        assertEquals(-1500L, parseMoneyCents("−15"))
        assertNull(parseMoneyCents(""))
        assertNull(parseMoneyCents("abc"))
        assertNull(parseMoneyCents("1.234"))
        assertNull(parseMoneyCents("1234567"))
        assertEquals("60", moneyInput(6000))
        assertEquals("12,50", moneyInput(1250))
        assertEquals("12.05", moneyInput(1205, '.'))
        assertEquals("-15", moneyInput(-1500))
    }
}
