@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * What the organizer does with the people registered: changes a registration, moves it to the waiting list and back,
 * and makes the draw that turns the registrations into the tournament. The test makes its own tournament with 4 places.
 */
class RegistrationsFlowTest : AdminE2eTest() {
    private var tournamentId = ""

    @AfterTest
    fun removeTheTournament() = onlyWithBackend { E2eApi.deleteTournamentsNamed(NAME) }

    private fun openRegistrations(vararg emaIds: String, places: Int = 4) {
        tournamentId = E2eRegistrationTournament.create(NAME, maxPlayers = places)
        emaIds.forEach { E2eRegistrationTournament.add(tournamentId, it) }
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.scrollListTo(NAME)
        c.clickButton(NAME)
        c.waitForText("Registrations open")
    }

    private fun moreActionsOf(name: String, action: String) {
        c.scrollListTo("More actions for $name")
        c.clickButton("More actions for $name")
        c.clickButton(action)
    }

    @Test
    fun changeSavesTheFoodAndThePayment() = e2e {
        openRegistrations(CARMEN)
        moreActionsOf("Carmen ALVAREZ", "Change")
        c.waitForText("Food restrictions")
        c.field("Food restrictions").performTextInputText("Vegan")
        c.clickButton("Paid")
        c.clickButton("Save")
        c.waitUntil(timeoutMillis = 30_000) {
            E2eRegistrationTournament.registration(tournamentId, CARMEN).let { it.getString("foodRestrictions") == "Vegan" && it.getBoolean("paid") }
        }
        c.waitForText("1 of 1 with a place have paid", substring = true)
    }

    @Test
    fun cancelOfChangeKeepsTheRegistration() = e2e {
        openRegistrations(CARMEN)
        moreActionsOf("Carmen ALVAREZ", "Change")
        c.field("Food restrictions").performTextInputText("Never saved")
        c.clickButton("Close")
        c.waitForNoText("Food restrictions")
        check(E2eRegistrationTournament.registration(tournamentId, CARMEN).getString("foodRestrictions").isEmpty()) { "Cancel saved the change" }
    }

    @Test
    fun aRegistrationGoesToTheWaitingListAndGetsItsPlaceBack() = e2e {
        openRegistrations(CARMEN)
        c.waitForText("1 of 4 places taken")
        moreActionsOf("Carmen ALVAREZ", "Move to the waiting list")
        c.waitUntil(timeoutMillis = 30_000) { E2eRegistrationTournament.registration(tournamentId, CARMEN).getString("status") == "WAITING" }
        c.waitForText("0 of 4 places taken")
        E2ePlatform.sleep(700)
        moreActionsOf("Carmen ALVAREZ", "Give a place")
        c.waitUntil(timeoutMillis = 30_000) { E2eRegistrationTournament.registration(tournamentId, CARMEN).getString("status") == "CONFIRMED" }
        c.waitForText("1 of 4 places taken")
    }

    @Test
    fun aDrawOfFewerThanSixteenPeopleSaysWhatItNeeds() = e2e {
        openRegistrations(*E2eRegistrationTournament.emaIds(4).toTypedArray())
        c.clickButton("Close registrations")
        c.waitForText("Registrations closed")
        c.clickButton("Make the draw")
        c.waitForText("Make the draw?")
        c.clickLastButton("Make the draw")
        c.waitForText("The draw needs a multiple of 4 confirmed people, and at least 16.", substring = true)
        c.clickButton("Close")
        c.waitForText("Registrations closed")
    }

    @Test
    fun theDrawAsksFirstAndCancelKeepsTheRegistrations() = e2e {
        openRegistrations(*E2eRegistrationTournament.emaIds(16).toTypedArray(), places = 16)
        c.clickButton("Close registrations")
        c.waitForText("Registrations closed")
        c.clickButton("Make the draw")
        c.waitForText("Make the draw?")
        c.waitForText("The draw places the 16 confirmed people in 2 rounds.", substring = true)
        c.clickButton("Close")
        c.waitForNoText("Make the draw?")
        c.waitForText("Registrations closed")
    }

    @Test
    fun theDrawTurnsTheRegistrationsIntoTheTournament() = e2e {
        openRegistrations(*E2eRegistrationTournament.emaIds(16).toTypedArray(), places = 16)
        c.clickButton("Close registrations")
        c.waitForText("Registrations closed")
        c.clickButton("Make the draw")
        c.waitForText("Make the draw?")
        c.clickLastButton("Make the draw")
        c.waitUntil(timeoutMillis = 120_000) {
            val players = E2eApi.call("GET", "/public/tournaments/$tournamentId/players").json().optJSONArray("players")
            players != null && (0 until players.length()).count { players.getJSONObject(it).let { slot -> !slot.isNull("assignedEmaId") && slot.optString("assignedEmaId").isNotEmpty() } } == 16
        }
        // The tournament works as usual: it opens on its rounds.
        c.waitForTournamentScreen(timeoutMs = 60_000)
    }

    private companion object {
        const val NAME = "Test - Registrations flow UI"
        const val CARMEN = "10000119"
    }
}
