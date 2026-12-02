@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.onNodeWithTag
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The Registrations screen of the organizer: a tournament with registrations opens on it until its draw. The test makes
 * its own tournament with 4 places through the API, so the seed stays as it is.
 */
class RegistrationsTest : AdminE2eTest() {
    @AfterTest
    fun removeTheTournament() = onlyWithBackend { E2eApi.deleteTournamentsNamed(NAME) }

    private fun createTournament() {
        val body = """{"name":"$NAME","shortName":"REG UI","organizerIds":["seed-org-test-club"],"eventStartDate":"2027-02-20",""" +
            """"eventEndDate":"2027-02-21","hostCountry":"ES","hostCity":"Madrid","venueName":"Club","venueAddress":"Calle 1",""" +
            """"contactEmail":"org@example.test","isTeams":false,"numRounds":2,"roundSchedules":[{"roundId":1,"date":"2027-02-20",""" +
            """"startTime":"11:00"},{"roundId":2,"date":"2027-02-20","startTime":"12:00"}],"timeZone":"Europe/Madrid",""" +
            """"registration":{"maxPlayers":4,"closesOn":null,"slug":"reg-ui-${currentTimeMillis() % 1_000_000}"}}"""
        val reply = E2eApi.call("POST", "/tournaments", E2eApi.signIn(E2eAccounts.ADMIN), body)
        check(reply.status in 200..299) { "The tournament was not created: ${reply.status} ${reply.body}" }
    }

    private fun openRegistrations() {
        createTournament()
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.scrollListTo(NAME)
        c.clickButton(NAME)
        c.waitForText("Registrations open")
    }

    @Test
    fun aTournamentBeforeItsDrawOpensOnItsEmptyRegistrations() = e2e {
        openRegistrations()
        c.waitForText("Nobody has registered yet")
        c.waitForText("Link to register")
        c.waitForText("0 of 4 places taken")
    }

    @Test
    fun closingTheRegistrationsOffersTheDrawAndOpeningThemAgainTakesItAway() = e2e {
        openRegistrations()
        c.clickButton("Close registrations")
        c.waitForText("Registrations closed")
        c.waitForText("Nobody can register now. The draw can be made.")
        // The same button: a second press within half a second does nothing.
        E2ePlatform.sleep(700)
        c.clickButton("Open registrations")
        c.waitForText("Registrations open")
    }

    @Test
    fun theOrganizerAddsAPersonWhoTakesAPlace() = e2e {
        openRegistrations()
        c.clickButton("Add a person")
        // The EMA player is found as you type, in the form itself (Ernesto, 2026-12-02).
        c.onNodeWithTag("registration-ema-search").performTextInputText("10000119")
        c.waitForText("CARMEN ALVAREZ", substring = true)
        c.clickLastButton("CARMEN ALVAREZ")
        c.waitForText("10000119", substring = true)
        c.clickButton("Save")
        c.waitForText("1 of 4 places taken")
        c.waitForText("With a place (1)")
        // The list writes the name as "Carmen ALVAREZ".
        // The list is below the settings: on a tablet it starts out of view.
        c.scrollListTo("Carmen ALVAREZ")
        c.scrollListTo("EMA 10000119")
    }

    @Test
    fun aRemovedRegistrationLeavesTheList() = e2e {
        openRegistrations()
        c.clickButton("Add a person")
        c.onNodeWithTag("registration-ema-search").performTextInputText("10000119")
        c.waitForText("CARMEN ALVAREZ", substring = true)
        c.clickLastButton("CARMEN ALVAREZ")
        c.clickButton("Save")
        c.waitForText("With a place (1)")
        c.scrollListTo("More actions for Carmen ALVAREZ")
        c.clickButton("More actions for Carmen ALVAREZ")
        c.clickButton("Remove")
        c.waitForText("Remove the registration?")
        c.clickLastButton("Remove")
        c.waitForText("Nobody has registered yet")
    }

    @Test
    fun backReturnsToTheTournaments() = e2e {
        openRegistrations()
        c.clickButton("Back")
        c.waitForText(PROFILE_BUTTON)
    }

    private companion object {
        const val NAME = "Test - Registrations UI"
    }
}
