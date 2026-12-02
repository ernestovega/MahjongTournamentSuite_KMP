package com.etologic.mahjongtournamentsuite.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A registration without an EMA number: the number is pending. */
class EmaPendingTest {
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
