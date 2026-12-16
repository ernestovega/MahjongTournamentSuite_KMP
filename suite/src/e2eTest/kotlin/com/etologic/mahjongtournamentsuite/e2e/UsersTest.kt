@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The accounts of the Users screen that a Super Admin changes: a new account and the checks of its form, the password
 * reset emails, disabling and enabling an account, and deleting accounts. The tests that change an account work on
 * accounts of their own (`zz.*@e2e.test`), which they remove at the end, so the accounts of the seed stay as they are.
 */
class UsersTest : AdminE2eTest() {
    private val created = mutableListOf<String>()

    @BeforeTest
    fun emptyMailBoxAndRemoveOldAccounts() = onlyWithBackend {
        E2eApi.clearEmails()
        // A run that stopped half way can leave its accounts, which keep their EMA players.
        Accounts.deleteAllOfTests()
    }

    @AfterTest
    fun removeTheNewAccounts() = onlyWithBackend { created.forEach(Accounts::delete) }

    private fun newEmail(): String = "zz.${currentTimeMillis() % 10_000_000}.${created.size}@e2e.test".also { created += it }

    private fun openUsers() {
        start(E2eAccounts.ADMIN)
        c.clickButton("Users")
        c.waitForText("admin@e2e.test")
    }

    /** Narrows the list to [email] and selects it with "Select all shown". */
    private fun selectOnly(email: String) {
        c.field("Search").performTextInputText(email)
        c.waitForText("1 of", substring = true)
        c.clickButton("Select all shown (1)")
        c.waitForText("1 selected", substring = true)
    }

    /** Opens the details of [email]. The search field holds the same text, so the row is the last match. */
    private fun openAccount(email: String) {
        c.field("Search").performTextInputText(email)
        c.waitForText("1 of", substring = true)
        // The row, not its selection box nor the search field.
        c.onAllNodes(hasText(email) and hasClickAction() and !hasSetTextAction()).onFirst().performClick()
        c.waitForText("Delete account")
    }

    private fun openNewAccountForm() {
        openUsers()
        c.clickButton("New user")
        c.waitForText("Add account")
    }

    @Test
    fun anEmptyNewAccountHasNoCreateButtonAndSaysWhatIsMissing() = e2e {
        openNewAccountForm()
        // The sections of the form say what is missing; Create shows once the form has a change.
        c.waitForText("Missing")
        c.assertNoText("Create")
    }

    @Test
    fun aPlayerAccountNeedsAnEmaNumber() = e2e {
        openNewAccountForm()
        val email = newEmail()
        c.field("Email").performTextInputText(email)
        c.field("Confirm email").performTextInputText(email)
        c.clickButton("Global role")
        c.clickLastButton("Player")
        c.waitForText("A player account needs an EMA ID.")
        c.clickButton("Create")
        c.waitForText("Add account")
        check(Accounts.uidOf(email) == null) { "The account was created without an EMA number" }
    }

    @Test
    fun anEditorNeedsATournament() = e2e {
        openNewAccountForm()
        // A new account is an editor until the role changes.
        c.waitForText("An editor needs at least one tournament.")
        c.waitForText("No tournaments assigned")
    }

    @Test
    fun aConfirmationThatDiffersFromTheEmailStopsTheAccount() = e2e {
        openNewAccountForm()
        val email = newEmail()
        c.field("Email").performTextInputText(email)
        c.field("Confirm email").performTextInputText("other.$email")
        c.clickButton("Create")
        c.waitForText("Check this section")
        c.waitForText("Add account")
        check(Accounts.uidOf(email) == null) { "The account was created with two different emails" }
    }

    @Test
    fun aNewPlayerAccountIsCreatedWithItsEmaPlayerAndGetsTheEmailToChooseAPassword() = e2e {
        openNewAccountForm()
        val email = newEmail()
        c.field("Email").performTextInputText(email)
        c.field("Confirm email").performTextInputText(email)
        c.clickButton("Global role")
        c.clickLastButton("Player")
        // Carmen ALVAREZ (10000119) has no account in the seed.
        c.onNodeWithTag("user-ema-search").performTextInputText("10000119")
        c.waitForText("CARMEN ALVAREZ", substring = true)
        c.clickLastButton("CARMEN ALVAREZ")
        c.waitForNoText("A player account needs an EMA ID.")
        c.clickButton("Create")
        c.waitForText("Account created. Firebase sent a password-reset email to $email.")
        c.clickButton("Close")
        c.waitForNoText("Add account")
        c.waitUntil(timeoutMillis = 30_000) { Accounts.uidOf(email) != null }
        c.waitUntil(timeoutMillis = 30_000) { E2eApi.sentEmails().any { it.getString("to") == email } }
        c.field("Search").performTextInputText(email)
        c.waitForText(email)
        c.waitForText("10000119")
    }

    @Test
    fun anEmaPlayerThatAnotherAccountUsesSaysWhoAndCannotBeChosen() = e2e {
        val other = newEmail()
        Accounts.createPlayer(other, "10000119")
        openNewAccountForm()
        c.clickButton("Global role")
        c.clickLastButton("Player")
        c.onNodeWithTag("user-ema-search").performTextInputText("10000119")
        c.waitForText("Used by $other")
        c.clickLastButton("CARMEN ALVAREZ")
        c.waitForText("A player account needs an EMA ID.")
    }

    @Test
    fun theUntouchedFormGoesBackWithoutAsking() = e2e {
        openNewAccountForm()
        c.clickBackOf("Add account")
        c.waitForNoText("Add account")
        c.assertNoText("Discard")
    }

    @Test
    fun aTouchedFormAsksBeforeItLosesTheChanges() = e2e {
        openNewAccountForm()
        c.field("Email").performTextInputText("zz.lost@e2e.test")
        c.clickBackOf("Add account")
        c.waitForText("Discard")
        c.clickButton("Discard")
        c.waitForNoText("Add account")
        check(Accounts.uidOf("zz.lost@e2e.test") == null)
    }

    @Test
    fun aPasswordResetAsksFirstAndCancelSendsNothing() = e2e {
        openUsers()
        selectOnly(E2eAccounts.STRANGER)
        c.clickButton("Send password reset (1)")
        c.waitForText("Send password reset emails?")
        c.waitForText("The app sends an email to 1 account.", substring = true)
        c.clickButton("Close")
        c.waitForNoText("Send password reset emails?")
        check(E2eApi.sentEmails().isEmpty()) { "Cancel sent an email" }
    }

    @Test
    fun aPasswordResetGoesToTheSelectedAccount() = e2e {
        openUsers()
        selectOnly(E2eAccounts.STRANGER)
        c.clickButton("Send password reset (1)")
        c.clickLastButton("Send password reset (1)")
        c.waitUntil(timeoutMillis = 30_000) { E2eApi.sentEmails().isNotEmpty() }
        val mails = E2eApi.sentEmails()
        check(mails.size == 1 && mails[0].getString("to") == E2eAccounts.STRANGER) { "Unexpected emails: $mails" }
    }

    @Test
    fun anAccountIsDisabledAfterAQuestionAndEnabledAgain() = e2e {
        val email = newEmail()
        Accounts.create(email)
        openUsers()
        openAccount(email)
        c.clickButton("Disable account")
        c.waitForText("Disable account?")
        c.waitForText("$email will not be able to sign in. Its profile and history will remain.")
        c.clickButton("Disable")
        // A dialog says it is done.
        c.waitForText("$email is disabled.")
        c.clickButton("Close")
        c.waitUntil(timeoutMillis = 30_000) { Accounts.isDisabled(email) }
        // Enabling again is not destructive: it asks nothing.
        c.clickButton("Enable account")
        c.waitForText("$email is enabled.")
        c.clickButton("Close")
        c.waitForText("Disable account")
        check(!Accounts.isDisabled(email)) { "The account is still disabled" }
    }

    @Test
    fun cancelOfDisableKeepsTheAccountActive() = e2e {
        val email = newEmail()
        Accounts.create(email)
        openUsers()
        openAccount(email)
        c.clickButton("Disable account")
        c.clickButton("Close")
        c.waitForNoText("Disable account?")
        check(!Accounts.isDisabled(email)) { "Cancel disabled the account" }
    }

    @Test
    fun deletingAccountsAsksFirstAndCancelKeepsThem() = e2e {
        val email = newEmail()
        Accounts.create(email)
        openUsers()
        selectOnly(email)
        c.clickButton("Delete (1)")
        c.waitForText("Delete accounts?")
        c.waitForText("1 account will be deleted for good: the sign-in, the email, the alias and the photo.", substring = true)
        c.clickButton("Close")
        c.waitForNoText("Delete accounts?")
        check(Accounts.uidOf(email) != null) { "Cancel deleted the account" }
    }

    @Test
    fun theSelectedAccountsAreDeletedForGood() = e2e {
        val email = newEmail()
        Accounts.create(email)
        openUsers()
        selectOnly(email)
        c.clickButton("Delete (1)")
        c.clickLastButton("Delete (1)")
        c.waitForText("Deleted")
        c.clickButton("Close")
        c.waitForText("0 of", substring = true)
        check(Accounts.uidOf(email) == null) { "The account is still there" }
    }

    @Test
    fun deleteAccountOfTheDetailsAsksAndRemovesIt() = e2e {
        val email = newEmail()
        Accounts.create(email)
        openUsers()
        openAccount(email)
        c.clickButton("Delete account")
        c.waitForText("Delete account?")
        c.waitForText("$email will be deleted for good", substring = true)
        c.clickLastButton("Delete")
        c.waitUntil(timeoutMillis = 30_000) { Accounts.uidOf(email) == null }
    }

    /** The accounts of the local backend, through its API, as a Super Admin. */
    private object Accounts {
        private val token by lazy { E2eApi.signIn(E2eAccounts.ADMIN) }

        private fun all(): List<org.json.JSONObject> {
            val list = E2eApi.call("GET", "/admin/users", token).json().getJSONArray("users")
            return (0 until list.length()).map { list.getJSONObject(it) }
        }

        fun uidOf(email: String): String? = all().firstOrNull { it.optString("email") == email }?.getString("uid")

        fun isDisabled(email: String): Boolean = all().first { it.optString("email") == email }.optBoolean("disabled")

        /** An editor of the live tournament: a role that needs no EMA player. */
        fun create(email: String) {
            val body = """{"email":"$email","alias":"","role":"EDITOR","tournamentAssignments":[{"tournamentId":"test-live-ongoing","role":"EDITOR"}]}"""
            val reply = E2eApi.call("POST", "/admin/users", token, body)
            check(reply.status in 200..299) { "Creating $email failed: ${reply.status} ${reply.body}" }
        }

        fun deleteAllOfTests() = all().filter { it.optString("email").startsWith("zz.") }.forEach { E2eApi.call("DELETE", "/admin/users/${it.getString("uid")}", token) }

        /** A player account of the EMA player [emaId]. */
        fun createPlayer(email: String, emaId: String) {
            val reply = E2eApi.call("POST", "/admin/users", token, """{"email":"$email","alias":"","role":"PLAYER","emaId":"$emaId"}""")
            check(reply.status in 200..299) { "Creating $email failed: ${reply.status} ${reply.body}" }
        }

        fun delete(email: String) {
            uidOf(email)?.let { E2eApi.call("DELETE", "/admin/users/$it", token) }
        }
    }
}
