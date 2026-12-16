@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import com.etologic.mahjongtournamentsuite.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.e2e.E2eApi
import com.etologic.mahjongtournamentsuite.e2e.onlyWithBackend
import com.etologic.mahjongtournamentsuite.e2e.waitForText
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * Results hidden until the prize giving: the ranking of the players stays as it was before the first hidden round, and
 * says so. The test hides the results through the API and puts the tournament back after.
 */
class PlayerHiddenResultsTest : PlayerE2eTest() {
    @AfterTest
    fun restoreData() = onlyWithBackend { E2eApi.reset(LIVE_ID) }

    @Test
    fun theRankingSaysItIsFrozenUntilThePrizeGiving() = e2e {
        val token = E2eApi.signIn(E2eAccounts.ADMIN)
        val reply = E2eApi.call("POST", "/tournaments/$LIVE_ID/results-visibility", token, """{"hideResultsFromRound":2}""")
        check(reply.status == 200) { "Hiding the results failed: ${reply.status}" }
        start(E2eAccounts.PLAYER, ready = "Mine")
        c.openTournament("Test - Live ongoing tournament")
        c.waitForText("Me")
        c.clickButton("Ranking")
        c.waitForText("Ranking frozen after round 1. The final results come at the prize giving.")
    }

    private companion object {
        const val LIVE_ID = "test-live-ongoing"
    }
}
