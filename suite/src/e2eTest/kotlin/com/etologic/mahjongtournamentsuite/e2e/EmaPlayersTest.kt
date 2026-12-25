@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The EMA players of the registry that a Super Admin changes: a new player and the checks of its form, a change of
 * name, and deleting players, which deactivates the ones with results instead. The tests work on players of their own
 * (EMA numbers 199xxxxx) and remove them at the end, so the 160 players of the seed stay as they are.
 */
class EmaPlayersTest : AdminE2eTest() {
    @BeforeTest
    @AfterTest
    fun removeTheTestPlayers() = onlyWithBackend { Registry.deleteAllOfTests() }

    private fun openEmaPlayers() {
        start(E2eAccounts.ADMIN)
        c.clickButton("EMA players")
        c.waitForText("players ·", substring = true)
    }

    /** Opens the details of the player [name] after a search of [emaId]: the search field holds the number too. */
    private fun openPlayer(emaId: String, name: String) {
        c.onNode(hasTestTag("admin-search")).performTextInputText(emaId)
        c.waitForText("1 player ·", substring = true)
        c.onAllNodes(hasText(name, substring = true) and hasClickAction() and !hasSetTextAction()).onFirst().performClick()
        c.waitForText("EMA number")
    }

    private fun openNewPlayerForm() {
        openEmaPlayers()
        c.clickButton("New player")
        c.waitForText("First name")
    }

    @Test
    fun theDetailsOfAPlayerShowItsNumberCountryAndStatus() = e2e {
        openEmaPlayers()
        openPlayer("10000119", "CARMEN ALVAREZ")
        c.waitForText("10000119")
        c.waitForText("Switzerland")
        c.waitForText("Active")
        listOf("Edit", "Choose photo").forEach { c.waitForText(it) }
    }

    @Test
    fun anEmptyNewPlayerSaysWhatIsMissing() = e2e {
        openNewPlayerForm()
        // A form of one section has no side index, so no "Missing" mark there (Ernesto, 2026-12-22): its required
        // fields carry the asterisk, and Create waits off.
        c.waitForText("EMA number")
        // Create works once the form has a change.
        c.assertNoEnabledButton("Create")
    }

    @Test
    fun aNewPlayerWithoutLastNameIsNotCreated() = e2e {
        openNewPlayerForm()
        val emaId = Registry.newId()
        c.field("EMA number").performTextInputText(emaId)
        c.field("First name").performTextInputText("Zeta")
        c.clickButton("Create")
        c.waitForText("Last name is required.")
        c.clickButton("Close")
        c.waitForText("First name")
        check(!Registry.exists(emaId)) { "The player was created without a last name" }
    }

    @Test
    fun aNewPlayerIsCreatedAndShowsInTheList() = e2e {
        openNewPlayerForm()
        val emaId = Registry.newId()
        c.field("EMA number").performTextInputText(emaId)
        c.field("First name").performTextInputText("Zeta")
        c.field("Last name").performTextInputText("TESTER")
        c.chooseInSelectField("Country", "Spain")
        c.clickButton("Create")
        c.waitUntil(timeoutMillis = 30_000) { Registry.exists(emaId) }
        c.waitForNoText("First name")
        c.onNode(hasTestTag("admin-search")).performTextInputText(emaId)
        c.waitForText("ZETA TESTER", substring = true)
        check(Registry.player(emaId).getString("country") == "ESP")
    }

    @Test
    fun anEmaNumberThatAnotherPlayerHasIsRefused() = e2e {
        openNewPlayerForm()
        c.field("EMA number").performTextInputText("10000119")
        c.field("First name").performTextInputText("Zeta")
        c.field("Last name").performTextInputText("COPY")
        c.chooseInSelectField("Country", "Spain")
        c.clickButton("Create")
        // The form stays open with the reason, and the player of the seed keeps its name.
        c.waitForText("This EMA number already exists.")
        c.clickButton("Close")
        c.waitForText("First name")
        check(Registry.player("10000119").getString("lastName") == "ALVAREZ")
    }

    @Test
    fun aChangedNameIsSaved() = e2e {
        val emaId = Registry.create("Zeta", "BEFORE")
        openEmaPlayers()
        openPlayer(emaId, "ZETA BEFORE")
        c.clickButton("Edit")
        c.waitForText("Edit player")
        c.field("Last name").performTextReplacementText("AFTER")
        c.clickButton("Save")
        c.waitUntil(timeoutMillis = 30_000) { Registry.player(emaId).getString("lastName") == "AFTER" }
        c.waitForText("ZETA AFTER", substring = true)
    }

    @Test
    fun leavingAChangedFormAsksAndDiscardKeepsTheName() = e2e {
        val emaId = Registry.create("Zeta", "KEPT")
        openEmaPlayers()
        openPlayer(emaId, "ZETA KEPT")
        c.clickButton("Edit")
        c.field("Last name").performTextReplacementText("LOST")
        c.clickBackOf("Edit player")
        c.waitForText("Discard")
        c.clickButton("Discard")
        c.waitForNoText("Edit player")
        check(Registry.player(emaId).getString("lastName") == "KEPT")
    }

    @Test
    fun aPlayerWithoutResultsIsDeletedForGood() = e2e {
        val emaId = Registry.create("Zeta", "GONE")
        openEmaPlayers()
        c.onNode(hasTestTag("admin-search")).performTextInputText(emaId)
        c.waitForText("1 player ·", substring = true)
        c.clickButton("Select all shown (1)")
        c.clickButton("Delete (1)")
        c.waitForText("Delete the EMA players?")
        c.waitForText("Deleting cannot be undone.", substring = true)
        c.clickLastButton("Delete players (1)")
        c.waitForText("Deleted")
        c.clickButton("Close")
        c.waitUntil(timeoutMillis = 30_000) { !Registry.exists(emaId) }
    }

    @Test
    fun aPlayerWithResultsWouldBeDeactivatedAndCancelKeepsIt() = e2e {
        openEmaPlayers()
        c.onNode(hasTestTag("admin-search")).performTextInputText("10000119")
        c.waitForText("1 player ·", substring = true)
        c.clickButton("Select all shown (1)")
        c.clickButton("Delete (1)")
        c.waitForText("1 player has results in tournaments, so it will be deactivated instead of deleted.", substring = true)
        c.waitForText("CARMEN ALVAREZ (10000119)")
        c.waitForText("• Test - Live ongoing tournament")
        c.clickButton("Close")
        c.waitForNoText("Delete the EMA players?")
        check(!Registry.player("10000119").optBoolean("disabled")) { "Cancel deactivated the player" }
    }

    /** The EMA registry of the local backend, through its API, as a Super Admin. */
    private object Registry {
        private val token by lazy { E2eApi.signIn(E2eAccounts.ADMIN) }
        private var next = 0

        private fun all(): List<org.json.JSONObject> {
            val list = E2eApi.call("GET", "/ema-player-registry", token).json().getJSONArray("players")
            return (0 until list.length()).map { list.getJSONObject(it) }
        }

        fun newId(): String = "199${((currentTimeMillis() / 10 + next++) % 100_000).toString().padStart(5, '0')}"

        fun exists(emaId: String): Boolean = all().any { it.getString("emaId") == emaId }

        fun player(emaId: String): org.json.JSONObject = all().first { it.getString("emaId") == emaId }

        fun create(firstName: String, lastName: String): String {
            val emaId = newId()
            val reply = E2eApi.call("POST", "/ema-player-registry", token, """{"emaId":"$emaId","firstName":"$firstName","lastName":"$lastName","country":"ESP"}""")
            check(reply.status in 200..299) { "Creating $emaId failed: ${reply.status} ${reply.body}" }
            return emaId
        }

        fun deleteAllOfTests() {
            val ids = all().map { it.getString("emaId") }.filter { it.startsWith("199") }
            if (ids.isNotEmpty()) E2eApi.call("POST", "/ema-player-registry/delete", token, """{"emaIds":[${ids.joinToString(",") { "\"$it\"" }}]}""")
        }
    }
}
