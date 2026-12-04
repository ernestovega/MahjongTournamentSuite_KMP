@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The permissions of one account: the Super Admin ticks or unticks single permissions of its role, goes back to the
 * role as it is, or saves the changes as a new role. The account of the test is an editor of the live tournament, and
 * the account and the roles that the test makes are removed at the end.
 */
class AccountPermissionsTest : AdminE2eTest() {
    private val email = "zz.perms.${currentTimeMillis() % 1_000_000}@e2e.test"

    @BeforeTest
    fun createTheAccount() = onlyWithBackend {
        Api.clean()
        val body = """{"email":"$email","alias":"","role":"EDITOR","tournamentAssignments":[{"tournamentId":"test-live-ongoing","role":"EDITOR"}]}"""
        val reply = E2eApi.call("POST", "/admin/users", Api.admin, body)
        check(reply.status in 200..299) { "Creating $email failed: ${reply.status} ${reply.body}" }
    }

    @AfterTest
    fun removeTheAccount() = onlyWithBackend { Api.clean() }

    private fun openPermissions() {
        start(E2eAccounts.ADMIN)
        c.clickButton("Users")
        c.field("Search").performTextInputText(email)
        c.waitForText("1 of", substring = true)
        c.onAllNodes(hasText(email) and hasClickAction() and !hasSetTextAction()).onFirst().performClick()
        c.clickButton("Permissions")
        c.waitForText("Role as Editor")
    }

    private fun untickVenues() {
        c.scrollListTo(VENUES)
        c.clickButton(VENUES)
        c.waitForText("Use the role as it is")
    }

    @Test
    fun aPermissionTakenAwayIsSavedForThatPersonOnly() = e2e {
        openPermissions()
        untickVenues()
        c.scrollListTo("Save")
        c.clickButton("Save")
        c.waitForText("The permissions of", substring = true)
        c.clickButton("OK")
        c.waitUntil(timeoutMillis = 30_000) { Api.user(email).toString().contains("tools.venues") }
    }

    @Test
    fun useTheRoleAsItIsUndoesTheTicks() = e2e {
        openPermissions()
        untickVenues()
        c.clickButton("Use the role as it is")
        c.waitForNoText("Use the role as it is")
        c.assertNoText("Save as a new role")
    }

    @Test
    fun cancelKeepsThePermissions() = e2e {
        openPermissions()
        untickVenues()
        c.scrollListTo("Cancel")
        c.clickButton("Cancel")
        c.waitForNoText("Role as Editor")
        check(!Api.user(email).toString().contains("tools.venues")) { "Cancel saved the change" }
    }

    @Test
    fun theChangesBecomeANewRoleWithAName() = e2e {
        openPermissions()
        untickVenues()
        c.clickButton("Save as a new role")
        c.waitForText("Name")
        c.field("Name").performTextReplacementText(ROLE)
        c.clickButton("Save")
        c.waitForText("The permissions of", substring = true)
        c.clickButton("OK")
        c.waitUntil(timeoutMillis = 30_000) { Api.roleIds().isNotEmpty() }
    }

    @Test
    fun aNewRoleCannotTakeTheNameOfAnother() = e2e {
        Api.createRole(ROLE)
        openPermissions()
        untickVenues()
        c.clickButton("Save as a new role")
        c.field("Name").performTextReplacementText(ROLE)
        c.waitForText("Another role already has this name.")
        c.clickButton("Cancel")
        c.waitForText("Role as Editor")
    }

    private object Api {
        val admin by lazy { E2eApi.signIn(E2eAccounts.ADMIN) }

        fun user(email: String): org.json.JSONObject {
            val list = E2eApi.call("GET", "/admin/users", admin).json().getJSONArray("users")
            return (0 until list.length()).map { list.getJSONObject(it) }.first { it.optString("email") == email }.getJSONObject("permissionSettings")
        }

        fun roleIds(): List<String> {
            val list = E2eApi.call("GET", "/admin/roles", admin).json().getJSONArray("custom")
            return (0 until list.length()).map { list.getJSONObject(it) }.filter { it.getString("name") == ROLE }.map { it.getString("id") }
        }

        fun createRole(name: String) {
            val reply = E2eApi.call("POST", "/admin/roles", admin, """{"name":"$name","base":"EDITOR","permissions":["tournament.view"]}""")
            check(reply.status in 200..299) { "Creating the role failed: ${reply.status} ${reply.body}" }
        }

        fun clean() {
            val list = E2eApi.call("GET", "/admin/users", admin).json().getJSONArray("users")
            (0 until list.length()).map { list.getJSONObject(it) }.filter { it.optString("email").startsWith("zz.perms.") }
                .forEach { E2eApi.call("DELETE", "/admin/users/${it.getString("uid")}", admin) }
            roleIds().forEach { E2eApi.call("DELETE", "/admin/roles/$it", admin) }
        }
    }

    private companion object {
        const val VENUES = "Find venues on the map"
        const val ROLE = "Zz e2e role"
    }
}
