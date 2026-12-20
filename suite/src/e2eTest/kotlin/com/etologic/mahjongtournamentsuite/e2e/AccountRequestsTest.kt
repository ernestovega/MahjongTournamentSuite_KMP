@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * A Club Admin removes an account from its organizations and can ask a Super Admin to disable or delete it; the Super
 * Admin approves or rejects the request in Users. The account of the test is a Club Admin of two organizations, one of
 * them of the Club Admin of the seed (club@e2e.test), and it is removed at the end.
 */
class AccountRequestsTest : AdminE2eTest() {
    private val email = "zz.request.${currentTimeMillis() % 1_000_000}@e2e.test"

    @BeforeTest
    fun createTheAccount() = onlyWithBackend {
        Api.deleteAllOfTests()
        val body = """{"email":"$email","alias":"","role":"CLUB_ADMIN","adminOrganizations":["$CLUB_ORG","seed-org-test-club"]}"""
        val reply = E2eApi.call("POST", "/admin/users", Api.admin, body)
        check(reply.status in 200..299) { "Creating $email failed: ${reply.status} ${reply.body}" }
    }

    @AfterTest
    fun removeTheAccount() = onlyWithBackend { Api.deleteAllOfTests() }

    private fun openAccount(account: String) {
        start(account, ready = PROFILE_BUTTON)
        // Right after the sign-in a tap on Users can be lost while the tournaments load (Android, 16-dic-2026), and the app
        // can even go back to the tournaments once they load (Android, 20-dic-2026). So Users is pressed again whenever
        // the tournaments, with their "New tournament", show, also between the tries of the search.
        // After a lost tap the next ones go as the click action of the button, which no touch can miss.
        var presses = 0
        fun toUsers() {
            repeat(3) {
                if (!c.isOnScreen("New tournament")) return@repeat
                if (presses++ == 0) {
                    c.clickButton("Users")
                } else {
                    runCatching {
                        c.onAllNodes((hasText("Users") or hasContentDescription("Users")) and hasClickAction()).onFirst()
                            .performSemanticsAction(SemanticsActions.OnClick)
                    }
                }
                runCatching { c.waitForNoText("New tournament", timeoutMs = 10_000) }
            }
        }
        toUsers()
        // The search can also be lost while the users load (Android, 17-dic-2026): it is typed again until the list
        // shows the one account.
        for (attempt in 1..4) {
            toUsers()
            runCatching { c.field("Search").performTextReplacement(email) }
            if (runCatching { c.waitForText("1 of", substring = true, timeoutMs = 20_000) }.isSuccess) break
        }
        c.waitForText("1 of", substring = true)
        c.onAllNodes(hasText(email) and hasClickAction() and !hasSetTextAction()).onFirst().performClick()
    }

    @Test
    fun aClubAdminRemovesTheAccountAndAsksToDisableIt() = e2e {
        openAccount(CLUB)
        c.clickButton("Remove from my organizations")
        c.waitForText("loses the organizations and the tournaments that are yours", substring = true)
        c.clickButton("And ask a Super Admin to disable the account")
        c.field("Reason for the Super Admins").performTextInputText("Left the club")
        c.clickLastButton("Remove")
        c.waitUntil(timeoutMillis = 30_000) { CLUB_ORG !in Api.organizationsOf(email) }
        check("seed-org-test-club" in Api.organizationsOf(email)) { "The other organization went too" }
        check(Api.requests().any { it.toString().contains("Left the club") }) { "No request for the Super Admins" }
    }

    @Test
    fun cancelKeepsTheAccountInTheOrganization() = e2e {
        openAccount(CLUB)
        c.clickButton("Remove from my organizations")
        c.clickButton("Close")
        c.waitForNoText("Reason for the Super Admins")
        check(CLUB_ORG in Api.organizationsOf(email)) { "Cancel removed the organization" }
    }

    @Test
    fun theSuperAdminApprovesARequestAndTheAccountIsDisabled() = e2e {
        Api.ask(email, "DISABLE", "Approve me")
        start(E2eAccounts.ADMIN)
        c.clickButton("Users")
        c.waitForText("asks to disable $email.", substring = true)
        c.waitForText("Reason: Approve me")
        c.clickButton("Approve")
        // Approving does what was asked, so it asks first like Disable account does.
        c.waitForText("Disable account?")
        c.clickButton("Disable")
        c.waitUntil(timeoutMillis = 30_000) { Api.isDisabled(email) }
        c.waitForNoText("asks to disable $email.", substring = true)
    }

    @Test
    fun theSuperAdminRejectsARequestAndTheAccountStays() = e2e {
        Api.ask(email, "DELETE", "Reject me")
        start(E2eAccounts.ADMIN)
        c.clickButton("Users")
        c.waitForText("asks to delete $email.", substring = true)
        c.clickButton("Reject")
        c.waitUntil(timeoutMillis = 30_000) { Api.requests().none { it.toString().contains("Reject me") } }
        check(Api.uidOf(email) != null && !Api.isDisabled(email)) { "Reject changed the account" }
    }

    private object Api {
        val admin by lazy { E2eApi.signIn(E2eAccounts.ADMIN) }
        private val club by lazy { E2eApi.signIn(CLUB) }

        private fun all(): List<org.json.JSONObject> {
            val list = E2eApi.call("GET", "/admin/users", admin).json().getJSONArray("users")
            return (0 until list.length()).map { list.getJSONObject(it) }
        }

        fun uidOf(email: String): String? = all().firstOrNull { it.optString("email") == email }?.getString("uid")

        fun isDisabled(email: String) = all().first { it.optString("email") == email }.optBoolean("disabled")

        fun organizationsOf(email: String): List<String> = all().first { it.optString("email") == email }.getJSONArray("adminOrganizations").let { list ->
            (0 until list.length()).map { list.getString(it) }
        }

        fun requests(): List<org.json.JSONObject> {
            val list = E2eApi.call("GET", "/admin/account-requests", admin).json().getJSONArray("requests")
            return (0 until list.length()).map { list.getJSONObject(it) }
        }

        /** The Club Admin of the seed asks to [kind] the account and removes it from its organization. */
        fun ask(email: String, kind: String, reason: String) {
            val reply = E2eApi.call("POST", "/admin/users/${uidOf(email)}/removal", club, """{"kind":"$kind","reason":"$reason"}""")
            check(reply.status in 200..299) { "The request failed: ${reply.status} ${reply.body}" }
        }

        fun deleteAllOfTests() = all().filter { it.optString("email").startsWith("zz.request.") }.forEach { E2eApi.call("DELETE", "/admin/users/${it.getString("uid")}", admin) }
    }

    private companion object {
        const val CLUB = "club@e2e.test"
        const val CLUB_ORG = "seed-org-broken-logo"
    }
}
