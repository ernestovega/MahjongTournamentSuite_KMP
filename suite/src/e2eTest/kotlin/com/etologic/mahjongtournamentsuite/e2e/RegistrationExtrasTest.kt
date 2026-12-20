@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The extra options of the registration form (the lunch, the dinner, the T-shirt): the organizer adds them, changes
 * them, puts them in order and removes them. The test makes its own tournament with registrations through the API.
 */
class RegistrationExtrasTest : AdminE2eTest() {
    /**
     * Opens the menu of an option by its click action: the floating "Add a person" can cover the button of the last
     * option, and a touch there would open the form of a new person.
     */
    private fun openActionsOf(option: String) {
        c.waitForText("More actions for $option")
        c.onNode(hasContentDescription("More actions for $option")).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
    }

    private var tournamentId = ""

    @AfterTest
    fun removeTheTournament() = onlyWithBackend { E2eApi.deleteTournamentsNamed(NAME) }

    private fun openRegistrations(vararg extras: String) {
        E2eApi.deleteTournamentsNamed(NAME)
        val body = """{"name":"$NAME","shortName":"REGX UI","organizerIds":["seed-org-test-club"],"eventStartDate":"2027-02-20",""" +
            """"eventEndDate":"2027-02-21","hostCountry":"ES","hostCity":"Madrid","venueName":"Club","venueAddress":"Calle 1",""" +
            """"contactEmail":"org@example.test","isTeams":false,"numRounds":2,"roundSchedules":[{"roundId":1,"date":"2027-02-20",""" +
            """"startTime":"11:00"},{"roundId":2,"date":"2027-02-20","startTime":"12:00"}],"timeZone":"Europe/Madrid",""" +
            """"registration":{"maxPlayers":4,"closesOn":null,"slug":"regx-ui-${currentTimeMillis() % 1_000_000}"}}"""
        val reply = E2eApi.call("POST", "/tournaments", token, body)
        check(reply.status in 200..299) { "The tournament was not created: ${reply.status} ${reply.body}" }
        tournamentId = reply.json().let { it.optString("id").ifEmpty { it.getJSONObject("tournament").getString("id") } }
        if (extras.isNotEmpty()) {
            val options = E2eApi.call("PUT", "/tournaments/$tournamentId/registration-options", token, """{"feeCents":3000,"currency":"EUR","extras":[${extras.joinToString(",")}]}""")
            check(options.status in 200..299) { "The options were not saved: ${options.status} ${options.body}" }
        }
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.scrollListTo(NAME)
        c.clickButton(NAME)
        c.waitForText("Registrations open")
        c.onNodeWithTag("registration-extras").performScrollTo()
        c.waitForText("Extra options")
    }

    private fun extras(): List<org.json.JSONObject> {
        val list = E2eApi.call("GET", "/tournaments/$tournamentId/registrations", token).json().getJSONObject("settings").getJSONArray("extras")
        return (0 until list.length()).map { list.getJSONObject(it) }
    }

    private fun titles() = extras().map { it.getString("title") }

    private fun addOption() {
        c.onNodeWithTag("registration-extras-add").performScrollTo().performClick()
        c.waitForText("New extra option")
    }

    private fun clickTag(tag: String) = c.onNodeWithTag(tag).performScrollTo().performClick()

    @Test
    fun withoutOptionsTheTitleExplainsThemInATooltip() = e2e {
        openRegistrations()
        c.onNode(hasContentDescription("More information") and hasAnyAncestor(hasTestTag("registration-extras"))).assertExists()
        // Not as a text of the section. On iOS the touch of the scroll can show the tooltip, which is in its own popup.
        val inSection = hasAnyAncestor(hasTestTag("registration-extras"))
        c.onAllNodes(hasText("Ask what you need when people register", substring = true) and inSection).assertCountEquals(0)
    }

    @Test
    fun aYesNoOptionIsSavedWithItsPrices() = e2e {
        openRegistrations()
        addOption()
        c.onNodeWithTag("registration-extra-title").performTextInputText("Lunch")
        c.onNodeWithTag("registration-extra-price-yes").performTextInputText("15")
        c.onNodeWithTag("registration-extra-price-no").performTextInputText("-5")
        clickTag("registration-extra-required")
        clickTag("registration-extra-save")
        c.waitForNoText("New extra option")
        c.waitUntil(timeoutMillis = 30_000) { titles() == listOf("Lunch") }
        val lunch = extras().single()
        check(lunch.getString("type") == "YES_NO" && lunch.getBoolean("required")) { "Unexpected option: $lunch" }
        c.waitForText("Lunch")
        c.waitForText("required", substring = true)
    }

    @Test
    fun anOptionWithoutQuestionCannotBeSaved() = e2e {
        openRegistrations()
        addOption()
        c.onNodeWithTag("registration-extra-save").assertIsNotEnabled()
        c.clickButton("Close")
        c.waitForNoText("New extra option")
        check(extras().isEmpty()) { "Cancel saved an option" }
    }

    @Test
    fun aChoiceOfSeveralOptionsKeepsItsChoices() = e2e {
        openRegistrations()
        addOption()
        c.onNodeWithTag("registration-extra-title").performTextInputText("T-shirt size")
        clickTag("registration-extra-type-ONE")
        c.onNodeWithTag("registration-extra-option-0").performTextInputText("S")
        c.onNodeWithTag("registration-extra-option-1").performTextInputText("M")
        // A list starts with two choices.
        clickTag("registration-extra-add-option")
        c.onNodeWithTag("registration-extra-option-2").performTextInputText("XL")
        c.onNodeWithTag("registration-extra-option-price-2").performTextInputText("2")
        clickTag("registration-extra-save")
        c.waitUntil(timeoutMillis = 30_000) { titles() == listOf("T-shirt size") }
        val labels = extras().single().getJSONArray("options").let { o -> (0 until o.length()).map { o.getJSONObject(it).getString("label") } }
        check(labels == listOf("S", "M", "XL")) { "Unexpected choices: $labels" }
        c.waitForText("One option: S, M, XL", substring = true)
    }

    @Test
    fun aTextQuestionIsSaved() = e2e {
        openRegistrations()
        addOption()
        c.onNodeWithTag("registration-extra-title").performTextInputText("Club")
        clickTag("registration-extra-type-TEXT")
        clickTag("registration-extra-save")
        c.waitUntil(timeoutMillis = 30_000) { extras().singleOrNull()?.getString("type") == "TEXT" }
        c.waitForText("Free text", substring = true)
    }

    @Test
    fun changeRenamesAnOption() = e2e {
        openRegistrations(LUNCH)
        openActionsOf("Lunch")
        c.clickButton("Change")
        c.waitForText("Change extra option")
        c.onNodeWithTag("registration-extra-title").performTextReplacementText("Dinner")
        clickTag("registration-extra-save")
        c.waitUntil(timeoutMillis = 30_000) { titles() == listOf("Dinner") }
        c.waitForText("Dinner")
    }

    @Test
    fun moveDownPutsTheOptionsInAnotherOrder() = e2e {
        openRegistrations(LUNCH, DINNER)
        openActionsOf("Lunch")
        c.clickButton("Move down")
        c.waitUntil(timeoutMillis = 30_000) { titles() == listOf("Dinner", "Lunch") }
        E2ePlatform.sleep(700)
        openActionsOf("Lunch")
        c.clickButton("Move up")
        c.waitUntil(timeoutMillis = 30_000) { titles() == listOf("Lunch", "Dinner") }
    }

    @Test
    fun anOptionCanShowOnlyAfterYesToAnother() = e2e {
        openRegistrations(LUNCH)
        addOption()
        c.onNodeWithTag("registration-extra-title").performTextInputText("Vegetarian lunch")
        c.chooseInSelectField("Show", "Only after Yes to: Lunch")
        clickTag("registration-extra-save")
        c.waitUntil(timeoutMillis = 30_000) { titles() == listOf("Lunch", "Vegetarian lunch") }
        check(extras()[1].getString("dependsOn") == "lunch") { "Unexpected option: ${extras()[1]}" }
        c.waitForText("only after Yes to «Lunch»", substring = true)
    }

    @Test
    fun removeAsksFirstAndCancelKeepsTheOption() = e2e {
        openRegistrations(LUNCH)
        openActionsOf("Lunch")
        c.clickButton("Remove")
        c.waitForText("Remove the option")
        c.waitForText("Remove «Lunch»? Its answers will no longer show.")
        c.clickButton("Close")
        c.waitForNoText("Remove the option")
        check(titles() == listOf("Lunch")) { "Cancel removed the option" }
    }

    @Test
    fun aRemovedOptionLeavesTheForm() = e2e {
        openRegistrations(LUNCH)
        openActionsOf("Lunch")
        c.clickButton("Remove")
        c.onNodeWithTag("registration-extra-remove-confirm").performClick()
        c.waitUntil(timeoutMillis = 30_000) { extras().isEmpty() }
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodes(hasContentDescription("More actions for Lunch")).fetchSemanticsNodes().isEmpty() }
    }

    private companion object {
        const val NAME = "Test - Registration extras UI"
        const val LUNCH = """{"id":"lunch","title":"Lunch","type":"YES_NO","options":[{"id":"yes","label":"","priceCents":1500},{"id":"no","label":"","priceCents":0}]}"""
        const val DINNER = """{"id":"dinner","title":"Dinner","type":"YES_NO","options":[{"id":"yes","label":"","priceCents":2000},{"id":"no","label":"","priceCents":0}]}"""
        val token by lazy { E2eApi.signIn(E2eAccounts.ADMIN) }
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertIsNotEnabled() = assertIsNotEnabled()
