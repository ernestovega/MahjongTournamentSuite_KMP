package com.etologic.mahjongtournamentsuite.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A registration without an EMA number: the pending number and the country that registers the person at the EMA. */
class EmaPendingTest {
    private val iso2 = mapOf("ESP" to "ES", "FRA" to "FR", "XXX" to "")

    @Test
    fun onlyThePersonFromTheCountryOfTheTournamentIsRegisteredByItsFederation() {
        assertTrue(sameCountryAs(" esp ", "es", iso2::get))
        assertFalse(sameCountryAs("FRA", "ES", iso2::get))
        assertFalse(sameCountryAs("ZZZ", "ES", iso2::get))
        assertFalse(sameCountryAs("XXX", "", iso2::get))
    }

    @Test
    fun aPendingNumberShowsNoEmaNumberAndIsAProblemOfTheEma() {
        val pending = AdminRegistration(
            emaId = "noema-0123456789abcdef",
            name = "ZOE",
            country = "ESP",
            status = RegistrationStatus.CONFIRMED,
            position = 1,
            problems = listOf(AdminRegistration.EMA_PENDING),
        )
        assertTrue(pending.emaPending)
        assertEquals("", pending.shownEmaId)
        assertTrue(pending.hasEmaProblem)
        assertFalse(pending.copy(problems = emptyList()).emaPending)
        assertEquals("noema-0123456789abcdef", pending.copy(problems = emptyList()).shownEmaId)
    }
}
