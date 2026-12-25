@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.etologic.mahjongtournamentsuite.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.e2e.E2eApi
import com.etologic.mahjongtournamentsuite.e2e.clickLastButton
import com.etologic.mahjongtournamentsuite.e2e.currentTimeMillis
import com.etologic.mahjongtournamentsuite.e2e.onlyWithBackend
import com.etologic.mahjongtournamentsuite.e2e.performTextReplacementText
import com.etologic.mahjongtournamentsuite.e2e.waitForNoText
import com.etologic.mahjongtournamentsuite.e2e.waitForText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The registration of a signed-in player with an EMA number: the details are already there and Confirm is enough
 * (Ernesto, 2026-12-01). The test makes its own tournament with 4 places through the API, so the seed stays as it is.
 */
class PlayerRegistrationTest : PlayerE2eTest() {
    @AfterTest
    fun removeTheTournament() = onlyWithBackend { E2eApi.deleteTournamentsNamed(NAME) }

    private fun openRegistrations(account: String = E2eAccounts.DONE, fromTheCard: Boolean = false) {
        val body = """{"name":"$NAME","shortName":"REG PL","organizerIds":["seed-org-test-club"],"eventStartDate":"2027-02-20",""" +
            """"eventEndDate":"2027-02-21","hostCountry":"ES","hostCity":"Madrid","venueName":"Club","venueAddress":"Calle 1",""" +
            """"contactEmail":"org@example.test","isTeams":false,"numRounds":2,"roundSchedules":[{"roundId":1,"date":"2027-02-20",""" +
            """"startTime":"11:00"},{"roundId":2,"date":"2027-02-20","startTime":"12:00"}],"timeZone":"Europe/Madrid",""" +
            """"registration":{"maxPlayers":4,"closesOn":null,"slug":"reg-pl-${currentTimeMillis() % 1_000_000}"}}"""
        val reply = E2eApi.call("POST", "/tournaments", E2eApi.signIn(E2eAccounts.ADMIN), body)
        check(reply.status in 200..299) { "The tournament was not created: ${reply.status} ${reply.body}" }
        // The player of a finished table: one with a table in play gets the "Go to my table" reminder and, on an iPhone,
        // the tap on the tournament can land on the floating button that opens the table.
        start(account, ready = "Mine")
        c.clickButton("All")
        if (fromTheCard) {
            // The Register button of the card opens the tournament on its registrations (2026-12-09).
            c.scrollListTo(NAME)
            val register = hasTestTag("tournament-register") and hasAnyAncestor(hasText(NAME))
            c.waitUntil(timeoutMillis = 10_000) { c.onAllNodes(register).fetchSemanticsNodes().isNotEmpty() }
            runCatching { c.onNode(register).performScrollTo() }
            c.onNode(register).performClick()
        } else {
            c.openTournament(NAME)
        }
        // A tournament that takes registrations is one page: the card with its state and the list (Ernesto, 2026-12-22).
        c.waitForText("Registrations are open")
    }

    /** Opens the form of the registration from the pink button: a floating one on a phone, in the top bar on a computer. */
    private fun openTheForm() {
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodesWithTag(ACTION).fetchSemanticsNodes().isNotEmpty() }
        c.onNodeWithTag(ACTION).performClick()
    }

    /** Presses the pink button of the top bar of the form, which waits off until the form is complete. */
    private fun pressTheTopBarButton(tag: String) {
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        c.onNodeWithTag(tag).performClick()
    }

    @Test
    fun theRegistrationsSayThatTheyAreOpenAndNobodyIsInYet() = e2e {
        openRegistrations()
        c.waitForText("Registrations are open")
        c.waitForText("Nobody has registered yet.")
        c.waitForText("Places")
        c.waitForText("0 / 4")
    }

    @Test
    fun theRegisterButtonOfTheCardOpensTheRegistrations() = e2e {
        openRegistrations(fromTheCard = true)
        c.waitForText("Registrations are open")
    }

    @Test
    fun aSignedInPlayerOnlyConfirmsAndGetsAPlace() = e2e {
        openRegistrations()
        openTheForm()
        // The details of the account are there already.
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodesWithTag("registration-own-data").fetchSemanticsNodes().isNotEmpty() }
        pressTheTopBarButton(SUBMIT)
        c.waitForText("You are registered, with place 1.", substring = true)
        c.clickLastButton("Close")
        c.waitForText("You have place 1")
        c.waitForText("1 / 4")
    }

    @Test
    fun cancellingTheRegistrationGivesThePlaceBack() = e2e {
        openRegistrations()
        openTheForm()
        pressTheTopBarButton(SUBMIT)
        c.waitForText("You are registered, with place 1.", substring = true)
        c.clickLastButton("Close")
        c.waitForText("You have place 1")
        openTheForm()
        // Leaving the tournament is at the end of the form of the own registration.
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodesWithTag("registration-cancel").fetchSemanticsNodes().isNotEmpty() }
        c.onNodeWithTag("registration-cancel").performScrollTo()
        c.onNodeWithTag("registration-cancel").performClick()
        c.waitForText("Cancel your registration?")
        c.clickLastButton("Cancel registration")
        c.waitForText("Nobody has registered yet.")
        c.waitForText("0 / 4")
    }

    /** The food restrictions of the profile of [account], read from the server. */
    private fun profileFood(account: String): String = E2eApi.call("GET", "/auth/me", E2eApi.signIn(account)).json().optString("foodRestrictions")

    private fun setProfileFood(account: String, food: String) {
        val reply = E2eApi.call("PUT", "/auth/me/food-restrictions", E2eApi.signIn(account), """{"foodRestrictions":"$food","consent":true}""")
        check(reply.status in 200..299) { "The food restrictions were not saved: ${reply.status} ${reply.body}" }
    }

    /**
     * A registration starts with the food restrictions of the profile. A change there asks where it goes (Ernesto,
     * 2026-12-02): "Only for this tournament" keeps the profile as it was.
     */
    @Test
    fun aChangedFoodRestrictionAsksWhereItGoes() = e2e {
        setProfileFood(E2eAccounts.DONE, "E2E lactose")
        try {
            openRegistrations()
            openTheForm()
            c.waitUntil(timeoutMillis = 30_000) { c.onAllNodesWithTag("registration-food").fetchSemanticsNodes().isNotEmpty() }
            c.onNodeWithTag("registration-food").performScrollTo()
            c.waitForText("E2E lactose")
            c.onNodeWithTag("registration-food").performTextReplacementText("E2E no gluten")
            // The consent comes ticked from the profile, where the person gave it.
            c.onNodeWithTag("registration-consent").performScrollTo()
            c.onNodeWithTag("registration-consent").assertIsOn()
            pressTheTopBarButton(SUBMIT)
            c.waitForText("Where should this change go?")
            c.waitForText("In my profile too")
            c.onNodeWithTag("food-scope-only-here").performClick()
            c.clickLastButton("Save")
            c.waitForText("You are registered, with place 1.", substring = true)
            assertEquals("E2E lactose", profileFood(E2eAccounts.DONE))
        } finally {
            setProfileFood(E2eAccounts.DONE, "")
        }
    }

    /**
     * An account without an EMA number registers only through "I have no EMA number", with the email of the account
     * filled in and read only (Ernesto, 2026-12-02). Its EMA number stays pending.
     */
    @Test
    fun anAccountWithoutAnEmaNumberRegistersWithItPending() = e2e {
        registerWithoutEmaNumber()
    }

    /**
     * The federation gave the number later: "I have my EMA number" finds it in the EMA registry and the registration
     * moves to it, with the name of the registry. Cancel of the picked number goes back to the search.
     */
    @Test
    fun theEmaNumberThatCameLaterIsWrittenInTheRegistration() = e2e {
        registerWithoutEmaNumber()
        // The button comes with the registration, a moment after the list shows it.
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodesWithTag("registration-ema-number").fetchSemanticsNodes().isNotEmpty() }
        c.onNodeWithTag("registration-ema-number").performScrollTo()
        c.onNodeWithTag("registration-ema-number").performClick()
        c.waitForText("My EMA number")
        c.onNodeWithTag("registration-ema-number-save").assertIsNotEnabled()
        c.onNodeWithTag("registration-ema-number-field").performTextInputText("10000119")
        c.onNode(hasText(CARMEN, substring = true, ignoreCase = true) and hasClickAction() and !hasSetTextAction()).performClick()
        // Cancel of the picked number goes back to the search, with what it had.
        c.onNodeWithTag("registration-ema-number-change").performClick()
        c.onNodeWithTag("registration-ema-number-field").performTextReplacementText("10000119")
        c.onNode(hasText(CARMEN, substring = true, ignoreCase = true) and hasClickAction() and !hasSetTextAction()).performClick()
        c.onNodeWithTag("registration-ema-number-save").performClick()
        c.waitForText("Your EMA number is saved, and the organization knows.")
        c.clickLastButton("Close")
        c.waitForNoText("EMA pending")
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodes(hasText(CARMEN, substring = true, ignoreCase = true)).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun registerWithoutEmaNumber() {
        openRegistrations(E2eAccounts.STRANGER)
        c.waitForText("Your account has no EMA number.", substring = true)
        // An account without an EMA number registers without it from the main button (Ernesto, 2026-12-22).
        openTheForm()
        c.waitForText("Register without EMA number")
        c.waitForText(E2eAccounts.STRANGER)
        c.waitForText("Ask your federation for your EMA number")
        c.onNodeWithTag("no-ema-name").performTextInputText("Ana Stranger")
        c.onNodeWithTag("no-ema-country").performScrollTo()
        c.onNodeWithTag("no-ema-country").performClick()
        c.onNodeWithTag("select-search").performTextInputText("Spain")
        c.onNode(hasText("Spain") and hasClickAction() and !hasSetTextAction()).performClick()
        pressTheTopBarButton("no-ema-submit")
        c.waitForText("Your EMA number is pending", substring = true)
        c.clickLastButton("Close")
        c.waitForText("EMA pending")
        c.waitForText("1 / 4")
    }

    private companion object {
        const val NAME = "Test - Player registration UI"
        const val CARMEN = "Carmen ALVAREZ"
        const val ACTION = "registration-action"
        const val SUBMIT = "registration-submit"
    }
}
