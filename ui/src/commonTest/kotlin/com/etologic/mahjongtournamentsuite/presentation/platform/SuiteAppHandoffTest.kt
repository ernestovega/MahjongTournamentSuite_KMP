package com.etologic.mahjongtournamentsuite.presentation.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SuiteAppHandoffTest {
    @Test
    fun onlyTheAppAskedForTakesTheTournamentAndOnlyOnce() {
        SuiteAppHandoff.request(SuiteApp.ADMIN, "t1")

        assertNull(SuiteAppHandoff.take(SuiteApp.PLAYER))
        assertEquals("t1", SuiteAppHandoff.take(SuiteApp.ADMIN))
        assertNull(SuiteAppHandoff.take(SuiteApp.ADMIN))
        assertNull(SuiteAppHandoff.requests.value)
    }

    @Test
    fun aNewRequestReplacesTheOneThatWaits() {
        SuiteAppHandoff.request(SuiteApp.ADMIN, "t1")
        SuiteAppHandoff.request(SuiteApp.PLAYER, "t2")

        assertNull(SuiteAppHandoff.take(SuiteApp.ADMIN))
        assertEquals("t2", SuiteAppHandoff.take(SuiteApp.PLAYER))
    }
}
