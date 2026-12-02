@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import com.etologic.mahjongtournamentsuite.e2e.currentTimeMillis
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The registration of a signed-in player with an EMA number: the details are already there and Confirm is enough
 * (Ernesto, 2026-12-01). The test makes its own tournament with 4 places through the API, so the seed stays as it is.
 */
class PlayerRegistrationTest : PlayerE2eTest() {
    @AfterTest
    fun removeTheTournament() = onlyWithBackend { E2eApi.deleteTournamentsNamed(NAME) }

    private fun openRegistrations() {
        val body = """{"name":"$NAME","shortName":"REG PL","organizerIds":["seed-org-test-club"],"eventStartDate":"2027-02-20",""" +
            """"eventEndDate":"2027-02-21","hostCountry":"ES","hostCity":"Madrid","venueName":"Club","venueAddress":"Calle 1",""" +
            """"contactEmail":"org@example.test","isTeams":false,"numRounds":2,"roundSchedules":[{"roundId":1,"date":"2027-02-20",""" +
            """"startTime":"11:00"},{"roundId":2,"date":"2027-02-20","startTime":"12:00"}],"timeZone":"Europe/Madrid",""" +
            """"registration":{"maxPlayers":4,"closesOn":null,"slug":"reg-pl-${currentTimeMillis() % 1_000_000}"}}"""
        val reply = E2eApi.call("POST", "/tournaments", E2eApi.signIn(E2eAccounts.ADMIN), body)
        check(reply.status in 200..299) { "The tournament was not created: ${reply.status} ${reply.body}" }
        // The player of a finished table: one with a table in play gets the "Go to my table" reminder and, on an iPhone,
        // the tap on the tournament can land on the floating button that opens the table.
        start(E2eAccounts.DONE, ready = "My tournaments")
        c.clickButton("All")
        c.openTournament(NAME)
        // A tournament that takes registrations opens on the list of the registrations.
        c.waitForText("Do you want to play?")
    }

    @Test
    fun theRegistrationsSayThatTheyAreOpenAndNobodyIsInYet() = e2e {
        openRegistrations()
        c.waitForText("Registrations are open")
        c.waitForText("Nobody has registered yet.")
        c.waitForText("0 of 4 places taken")
    }

    @Test
    fun aSignedInPlayerOnlyConfirmsAndGetsAPlace() = e2e {
        openRegistrations()
        c.clickButton("Register")
        c.waitForText("Check your details, change what you need, and confirm.")
        c.clickLastButton("Confirm")
        c.waitForText("You are registered, with place 1.", substring = true)
        c.clickLastButton("Close")
        c.waitForText("You have place 1")
        c.waitForText("1 of 4 places taken")
    }

    @Test
    fun cancellingTheRegistrationGivesThePlaceBack() = e2e {
        openRegistrations()
        c.clickButton("Register")
        c.clickLastButton("Confirm")
        c.waitForText("You are registered, with place 1.", substring = true)
        c.clickLastButton("Close")
        c.clickButton("My registration")
        c.clickLastButton("Cancel my registration")
        c.waitForText("Cancel your registration?")
        c.clickLastButton("Cancel registration")
        c.waitForText("Do you want to play?")
        c.waitForText("0 of 4 places taken")
    }

    private companion object {
        const val NAME = "Test - Player registration UI"
    }
}
