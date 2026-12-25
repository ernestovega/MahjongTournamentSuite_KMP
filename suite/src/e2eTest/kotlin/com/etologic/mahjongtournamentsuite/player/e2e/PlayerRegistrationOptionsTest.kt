@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.etologic.mahjongtournamentsuite.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.e2e.E2eApi
import com.etologic.mahjongtournamentsuite.e2e.E2eRegistrationTournament
import com.etologic.mahjongtournamentsuite.e2e.clickLastButton
import com.etologic.mahjongtournamentsuite.e2e.field
import com.etologic.mahjongtournamentsuite.e2e.onlyWithBackend
import com.etologic.mahjongtournamentsuite.e2e.performTextReplacementText
import com.etologic.mahjongtournamentsuite.e2e.waitForInfoTip
import com.etologic.mahjongtournamentsuite.e2e.waitForText
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * What a player answers when registering besides the details: the extra options of the organizer (lunch, menu, days,
 * a text), and in a team tournament the team, which each person writes, helped by the suggestions of the teams of
 * the tournament (no captain since 2026-12-23). The test makes its own
 * tournament through the API. done@e2e.test (EMA 10000141) registers.
 */
class PlayerRegistrationOptionsTest : PlayerE2eTest() {
    private var tournamentId = ""

    @AfterTest
    fun removeTheTournament() = onlyWithBackend { E2eApi.deleteTournamentsNamed(NAME) }

    private fun openRegistrations(isTeams: Boolean = false, extras: List<String> = emptyList(), registered: List<String> = emptyList()) {
        tournamentId = E2eRegistrationTournament.create(NAME, maxPlayers = 8, isTeams = isTeams, extras = extras)
        registered.forEach { E2eRegistrationTournament.add(tournamentId, it) }
        start(E2eAccounts.DONE, ready = "Mine")
        c.clickButton("All")
        c.openTournament(NAME)
        // A tournament that takes registrations is one page: the card with its state and the list (Ernesto, 2026-12-22).
        c.waitForText("Registrations are open")
    }

    private fun tag(tag: String) = c.onNodeWithTag(tag).performScrollTo()

    /** The pink button of the page: Register, or My registration once registered. */
    private fun openTheForm() {
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodesWithTag("registration-action").fetchSemanticsNodes().isNotEmpty() }
        c.onNodeWithTag("registration-action").performClick()
    }

    /** Confirm is the pink button of the top bar of the form, off until the form is complete. */
    private fun confirm() {
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodes(hasTestTag("registration-submit") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        c.onNodeWithTag("registration-submit").performClick()
    }

    @Test
    fun theExtraOptionsAreAnsweredWhenRegistering() = e2e {
        openRegistrations(extras = listOf(LUNCH, MENU, DAYS, ARRIVAL))
        openTheForm()
        // The required questions go in the first section, without a "Required" mark (Ernesto, 2026-12-23).
        c.waitForText("Lunch")
        tag("extra-lunch-yes").performClick()
        tag("extra-menu-fish").performClick()
        tag("extra-days-sat").performClick()
        tag("extra-days-sun").performClick()
        tag("extra-arrival-text").performTextInput("Friday night")
        confirm()
        c.waitForText("You are registered", substring = true)
        c.clickLastButton("Close")
        val answers = E2eRegistrationTournament.registration(tournamentId, DONE_EMA).getJSONObject("extras")
        check(answers.getJSONObject("lunch").getJSONArray("optionIds").getString(0) == "yes") { "Lunch: $answers" }
        check(answers.getJSONObject("menu").getJSONArray("optionIds").getString(0) == "fish") { "Menu: $answers" }
        check(answers.getJSONObject("days").getJSONArray("optionIds").length() == 2) { "Days: $answers" }
        check(answers.getJSONObject("arrival").getString("text") == "Friday night") { "Arrival: $answers" }
    }

    @Test
    fun aPersonJoinsTheTeamOfAnotherFromTheSuggestionsAndThenMakesItsOwn() = e2e {
        openRegistrations(isTeams = true, registered = listOf(MEMBER))
        E2eRegistrationTournament.setTeam(tournamentId, MEMBER, "Zz Dragones Rojos")
        openTheForm()
        confirm()
        c.waitForText("You are registered", substring = true)
        c.clickLastButton("Close")
        // A wide screen has My registration; a phone shows the missing team with its own button. Wait for one of them:
        // the notice of the missing team comes a moment after the dialog closes.
        c.waitUntil(timeoutMillis = 30_000) {
            c.onAllNodes((hasText("Set up my team") or hasText("My registration")) and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
        }
        val setUp = c.onAllNodes(hasText("Set up my team") and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
        c.clickButton(if (setUp) "Set up my team" else "My registration")
        c.waitForInfoTip("A team has 4 people.", substring = true)
        // Written another way, the team of the other person comes as a suggestion with how many people it has.
        c.field("Team name").performTextInputText("los dragones")
        c.waitForText("1/4")
        c.clickButton("Zz Dragones Rojos")
        c.clickButton("Join Zz Dragones Rojos")
        c.waitUntil(timeoutMillis = 30_000) { team()?.getJSONArray("members")?.length() == 2 }
        c.waitForText("Carmen ALVAREZ", substring = true)
        // A new name makes a new team; leaving takes the person out of it, and the empty team goes.
        c.field("Team name").performTextReplacementText("Zz Tigers")
        c.clickButton("Create the team")
        c.waitUntil(timeoutMillis = 30_000) { team()?.getString("name") == "Zz Tigers" }
        c.clickButton("Leave the team")
        c.waitUntil(timeoutMillis = 30_000) { team() == null }
    }

    private fun team(): org.json.JSONObject? {
        val teams = E2eApi.call("GET", "/public/tournaments/$tournamentId/registrations").json().getJSONArray("teams")
        return (0 until teams.length()).map { teams.getJSONObject(it) }.firstOrNull { team ->
            val members = team.getJSONArray("members")
            (0 until members.length()).any { members.getString(it) == DONE_EMA }
        }
    }

    private companion object {
        const val NAME = "Test - Player registration options UI"
        const val DONE_EMA = "10000141"
        const val MEMBER = "10000119"
        const val LUNCH = """{"id":"lunch","title":"Lunch","type":"YES_NO","required":true,"options":[{"id":"yes","label":"","priceCents":1500},{"id":"no","label":"","priceCents":0}]}"""
        const val MENU = """{"id":"menu","title":"Menu","type":"ONE","options":[{"id":"meat","label":"Meat","priceCents":0},{"id":"fish","label":"Fish","priceCents":0}]}"""
        const val DAYS = """{"id":"days","title":"Days","type":"MANY","options":[{"id":"sat","label":"Saturday","priceCents":0},{"id":"sun","label":"Sunday","priceCents":0}]}"""
        const val ARRIVAL = """{"id":"arrival","title":"Arrival","type":"TEXT","options":[]}"""
    }
}
