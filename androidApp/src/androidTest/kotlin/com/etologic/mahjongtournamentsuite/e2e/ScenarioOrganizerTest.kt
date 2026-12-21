package com.etologic.mahjongtournamentsuite.e2e

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The organizer of a game day scenario (docs/scenarios.md), on a tablet emulator with the real admin app in staging.
 * It is not a check of one screen: it prepares a whole tournament as a person would, from the plan that
 * scripts/rehearsal/scenario.mjs wrote. Without the scenario arguments it does nothing, so the normal test runs skip it.
 *
 * Phase "setup": signs in, creates the accounts that exist before the tournament in Users, creates the tournament in
 * the form (the app computes the draw), imports the players (first the file with mistakes, then the right one),
 * assigns the last slots by hand, and sends the invitations, typing the emails of the slots assigned by hand.
 *
 * Phase "play": presses Play of each round on the Timer, waits until the tables of the round close or its time with
 * the extra time is over, and closes the tables that stay open from the review of Round control.
 *
 * Arguments: e2eBackendUrl (the staging API), scenarioEmail and scenarioPassword (the bot admin), scenarioDir (the
 * folder of plan.json and the files on the device, /data/local/tmp/scenario by default), scenarioPhase.
 * Logs: adb logcat -s SCENARIO
 */
class ScenarioOrganizerTest : AdminE2eTest() {
    private val args = InstrumentationRegistry.getArguments()
    private val email = args.getString("scenarioEmail").orEmpty()
    private val password = args.getString("scenarioPassword").orEmpty()
    private val dir = args.getString("scenarioDir") ?: "/data/local/tmp/scenario"
    private val phase = args.getString("scenarioPhase") ?: "setup"
    private lateinit var plan: JSONObject

    private fun log(message: String) = Log.i(TAG, "[$phase] $message")

    private data class Slot(
        val slot: Int,
        val emaId: String,
        val name: String,
        val lastName: String,
        val email: String,
        val via: String,
        val accountBefore: Boolean,
        /** A player of an earlier game day, who comes back with that account. */
        val returning: Boolean,
    )

    private val slots: List<Slot> by lazy {
        val list = plan.getJSONArray("slots")
        (0 until list.length()).map { index ->
            list.getJSONObject(index).let {
                Slot(
                    it.getInt("slot"), it.getString("emaId"), it.getString("name"), it.getString("lastName"), it.getString("email"),
                    it.getString("via"), it.getBoolean("accountBefore"), it.optBoolean("returning"),
                )
            }
        }
    }

    @Before
    fun readPlan() {
        assumeTrue("Not a scenario run", email.isNotBlank() && password.isNotBlank())
        plan = JSONObject(shell("cat $dir/plan.json"))
        Intents.init()
    }

    @After
    fun releaseIntents() {
        if (email.isNotBlank()) runCatching { Intents.release() }
    }

    /** A file of the plan, copied into the app, so the file picker can hand it over as a person picks it. */
    private fun planFile(name: String): Uri {
        val target = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, name)
        target.writeText(shell("cat $dir/$name"))
        return Uri.fromFile(target)
    }

    /** The next time the app opens the file picker, the person picks this file. */
    private fun pickNext(name: String) = pickNext(planFile(name))

    private fun pickNext(uri: Uri) {
        intending(hasAction(Intent.ACTION_OPEN_DOCUMENT))
            .respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(uri)))
    }

    @Test
    fun organize() {
        when (phase) {
            "setup" -> setup()
            "play" -> play()
            else -> error("Unknown phase $phase")
        }
    }

    private fun setup() {
        log("${plan.getString("name")}: ${slots.size} players")
        app.launch()
        c.signIn(email, password)
        // An account that is a player and staff chooses the part of the app after the sign-in.
        c.waitForAnyText("Manager app", PROFILE_BUTTON, timeoutMs = 60_000)
        if (c.isOnScreen("What do you want to open?")) c.clickButton("Manager app")
        c.waitForText(PROFILE_BUTTON, timeoutMs = 60_000)
        // The players of earlier game days have their account already.
        slots.filter { it.accountBefore && !it.returning }.forEach { createAccountInUsers(it) }
        ensureTheOrganization()
        if (plan.has("byHand")) registrationsByHand()
        createTheTournamentWithTheForm()
        if (plan.has("createWith")) changeTheNumberOfPlayers()
        importThePlayers()
        slots.filter { it.via == "manual" }.forEach { assignByHand(it) }
        sendTheInvitations()
        log("setup done")
    }

    // Users: the accounts of some players exist before the tournament, as people who played other tournaments.

    private fun createAccountInUsers(slot: Slot) {
        if (!c.isOnScreen("New user")) {
            // The list moves while it loads, so a first tap can miss. The organizer taps again.
            repeat(3) {
                if (!c.isOnScreen("New user")) runCatching { c.settle(); c.clickButton("Users") }
                runCatching { c.waitForText("New user", timeoutMs = 20_000) }
            }
            c.waitForText("New user", timeoutMs = 30_000)
        }
        c.clickButton("New user")
        c.waitForText("Add account")
        c.field("Email").performTextInput(slot.email)
        c.field("Confirm email").performTextInput(slot.email)
        chooseInSelect("Global role", "Player")
        // The EMA player is found as you type, as in the registrations (2026-12-02): the suggestion of the number.
        val search = hasTestTag("user-ema-search")
        c.waitUntil(30_000) { c.onAllNodes(search).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(search).onLast().apply { runCatching { performScrollTo() } }.performTextInput(slot.emaId)
        val suggestion = hasTestTag("ema-suggestion-${slot.emaId}")
        c.waitUntil(30_000) { c.onAllNodes(suggestion).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(suggestion).onLast().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        c.waitUntil(30_000) { c.onAllNodes(hasTestTag("ema-picked")).fetchSemanticsNodes().isNotEmpty() }
        // The form saves with its button at the bottom (the pink one), which says Create for a new account.
        c.clickLastButton("Create")
        c.waitForText("Account created", substring = true, timeoutMs = 60_000)
        c.clickButton("Close")
        log("account of slot ${slot.slot} created")
    }

    // Organizations: every tournament has a main organizer. The game days are organized by one club, which the first
    // game day creates in Organizations and the next ones reuse.

    private fun ensureTheOrganization(name: String = ORGANIZATION) {
        // Organizations opens from the list of tournaments (its top bar button says Clubs), not from Users.
        if (c.isOnScreen("New user")) c.clickButton("Back")
        c.waitForText("New tournament", timeoutMs = 60_000)
        repeat(3) {
            if (!c.isOnScreen("New organization")) runCatching { c.settle(); c.clickButton("Clubs") }
            runCatching { c.waitForText("New organization", timeoutMs = 20_000) }
        }
        c.waitForText("New organization", timeoutMs = 30_000)
        runCatching { c.waitForAnyText(name, "There are no organizations yet.", timeoutMs = 30_000) }
        if (!c.isOnScreen(name)) {
            c.clickButton("New organization")
            c.waitForText("Club premises")
            c.field("Name").performTextInput(name)
            // A federation has no premises, so the dialog asks for less.
            c.onAllNodes(hasText("Federation") and hasClickAction()).onLast().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            c.waitForNoText("Club premises")
            chooseCountry("Spain")
            // The form of a new organization saves with Create (1 December).
            c.clickLastButton("Create")
            // Create is in the top bar of the form (only its icon on a phone): it goes away with the form.
            c.waitUntil(60_000) { c.onAllNodes(hasLabel("Create") and hasClickAction()).fetchSemanticsNodes().isEmpty() }
            c.waitForText(name, timeoutMs = 30_000)
            log("organization $name created")
        }
        c.clickButton("Back")
        c.waitForText("New tournament", timeoutMs = 60_000)
    }

    // Registrations, by hand in the screens (corners only, plan.byHand): the club admin runs a tournament of its club
    // with registrations from its creation to its draw, and a player registers and cancels in the player app.

    private val byHand by lazy { plan.getJSONObject("byHand") }
    private fun accountEmail(suffix: String) = email.replace("+mts-botadmin@", "+mts-$suffix@")

    private fun registrationsByHand() {
        ensureTheOrganization(CO_ORGANIZATION)
        makeTheClubAdmin()
        signOut()
        signInToTheAdmin(accountEmail("botclub"))
        createTheRegistrationTournament()
        changeTheLinkName()
        importTheGoogleForm()
        addAPersonByHand(byHand.getString("added"))
        signOut()
        registerAndCancelInThePlayerApp(accountEmail("cal01"))
        signOutOfThePlayerApp()
        signInToTheAdmin(accountEmail("botclub"))
        c.openTournament(byHand.getString("name"))
        c.waitForText("Export CSV", timeoutMs = 60_000)
        removeAndGiveThePlace(byHand.getString("removed"), byHand.getString("added"))
        drawRefusedUntilTheProblemsAreFixed()
        exportAndImportAgain()
        closeAndMakeTheDraw()
        signOut()
        signInToTheAdmin(email)
        log("registrations by hand done")
    }

    private fun signInToTheAdmin(account: String) {
        c.signIn(account, password)
        c.waitForAnyText("Manager app", PROFILE_BUTTON, timeoutMs = 60_000)
        if (c.isOnScreen("What do you want to open?")) c.clickButton("Manager app")
        c.waitForText(PROFILE_BUTTON, timeoutMs = 60_000)
        c.waitForText("New tournament", timeoutMs = 60_000)
    }

    /** The profile of the admin part: Logout, and the confirmation. */
    private fun signOut(profile: String = PROFILE_BUTTON) {
        if (c.isOnScreen("Back")) runCatching { c.clickButton("Back") }
        c.waitForText(profile, timeoutMs = 60_000)
        c.clickButton(profile)
        c.waitForText("Logout")
        c.clickButton("Logout")
        c.waitForText("Yes, sign out")
        c.clickButton("Yes, sign out")
        c.waitForText("Sign in", timeoutMs = 60_000)
    }

    private fun signOutOfThePlayerApp() = signOut("Profile")

    /** Users: the bot admin makes the plain account of the club admin the Club Admin of the club of the game days. */
    private fun makeTheClubAdmin() {
        repeat(3) {
            if (!c.isOnScreen("New user")) runCatching { c.settle(); c.clickButton("Users") }
            runCatching { c.waitForText("New user", timeoutMs = 20_000) }
        }
        c.waitForText("New user", timeoutMs = 30_000)
        c.onAllNodes(hasSetTextAction() and hasText("Search")).onFirst().performTextInput(CLUB_ADMIN)
        // The row of the account, not the search field that has the same text.
        val row = hasClickAction() and !hasSetTextAction() and hasText(CLUB_ADMIN)
        c.waitUntil(30_000) { c.onAllNodes(row).fetchSemanticsNodes().isNotEmpty() }
        // The row opens the details of the account (beside the list on a tablet), and Edit opens its form (2026-12-02).
        // While the list loads, a row does not open: the organizer taps again.
        for (attempt in 1..6) {
            if (c.isOnScreen("Send password-reset email")) break
            c.settle()
            runCatching { c.onAllNodes(row).onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) }
            runCatching { c.waitForText("Send password-reset email", timeoutMs = 10_000) }
        }
        c.waitForText("Send password-reset email", timeoutMs = 10_000)
        c.scrollListTo("Edit")
        c.clickLastButton("Edit")
        c.waitForText("Edit account", timeoutMs = 30_000)
        chooseInSelect("Global role", "Club Admin")
        c.waitForText("Add an organization", timeoutMs = 10_000)
        // The chip of the organization shows once the account is of the club; the field adds it.
        if (c.onAllNodes(hasContentDescription("Remove $ORGANIZATION", substring = true)).fetchSemanticsNodes().isEmpty()) {
            val choice = hasText(ORGANIZATION) and hasClickAction() and !hasSetTextAction() and !isDropdownList()
            val behind = c.onAllNodes(choice).fetchSemanticsNodes().size
            for (attempt in 1..4) {
                c.settle()
                runCatching { c.selectField("Add an organization").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) }
                if (runCatching { c.waitUntil(10_000) { c.onAllNodes(choice).fetchSemanticsNodes().size > behind } }.isSuccess) break
            }
            c.waitUntil(10_000) { c.onAllNodes(choice).fetchSemanticsNodes().size > behind }
            c.onAllNodes(choice).onLast().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            c.waitUntil(10_000) { c.onAllNodes(hasContentDescription("Remove $ORGANIZATION", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        }
        // Save (the check of the top bar, only its icon on a phone) works only with a change: an account that was already
        // Club Admin of the club (an earlier game day) has none, and its untouched form closes with Back.
        c.settle()
        if (c.onAllNodes(hasLabel("Save") and hasClickAction() and isEnabled()).fetchSemanticsNodes().isNotEmpty()) {
            c.clickButton("Save")
        } else {
            c.clickBackOf("Edit account")
        }
        c.waitForNoText("Edit account", timeoutMs = 60_000)
        c.clickButton("Back")
        c.waitForText("New tournament", timeoutMs = 60_000)
        log("the club admin is Club Admin of $ORGANIZATION")
    }

    /** The club admin creates the tournament of its club with registrations: 16 places, a co-organizer, 3 rounds. */
    private fun createTheRegistrationTournament() {
        c.clickButton("New tournament")
        c.waitForText("Short name")
        c.field("Name").performTextInput(byHand.getString("name"))
        c.field("Short name").performTextInput(byHand.getString("shortName"))
        setSwitch("Open registrations", true)
        c.waitForText("Places (optional)", timeoutMs = 10_000)
        c.field("Places (optional)").performTextInput(byHand.getInt("places").toString())
        c.field("Rounds").performTextReplacement(byHand.getInt("rounds").toString())
        setSwitch("Teams", false)
        c.field("Match duration (minutes)").performTextReplacement(plan.getInt("matchDurationMinutes").toString())
        c.clickLastButton("Organizers")
        // A club admin of one organization has it as main organizer already.
        c.waitForText(ORGANIZATION, timeoutMs = 30_000)
        // The field to add a co-organizer shows after its button.
        c.clickButton("Add a co-organizer")
        c.selectField("Add a co-organizer").tap()
        val choice = hasText(CO_ORGANIZATION) and hasClickAction() and !hasSetTextAction() and !isDropdownList()
        c.waitUntil(10_000) { c.onAllNodes(choice).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(choice).onLast().tap()
        c.waitUntil(10_000) { c.onAllNodes(hasContentDescription("Remove $CO_ORGANIZATION", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        c.clickLastButton("Venue")
        chooseCountry("Spain")
        c.field("City").performTextInput("Madrid")
        c.field("Venue name").performTextInput("Game day club")
        c.field("Address").performTextInput("Calle Mayor 1, Madrid")
        c.field("Contact email").performTextInput(slots.first().email.replace(Regex("\\+[^@]*"), ""))
        c.clickLastButton("Schedule")
        val rounds = byHand.getInt("rounds")
        c.waitForText("Round $rounds")
        val schedule = plan.getJSONArray("roundSchedules").getJSONObject(0)
        val (year, month, day) = schedule.getString("date").split("-")
        val dates = c.onAllNodes(hasSetTextAction() and hasText("Date"))
        val times = c.onAllNodes(hasSetTextAction() and hasText("Start"))
        repeat(rounds) { index ->
            dates[index].performTextReplacement("$day/$month/$year")
            times[index].performTextReplacement(schedule.getString("startTime"))
        }
        c.clickLastButton("General")
        c.clickButton("Create")
        // A tournament with registrations opens on its registrations, without players.
        c.waitForText("Nobody has registered yet", timeoutMs = 120_000)
        log("tournament with registrations created by the club admin, with $CO_ORGANIZATION as co-organizer")
    }

    private fun importTheGoogleForm() {
        val count = byHand.getJSONArray("form").length()
        pickNext("registrations-form.csv")
        c.clickButton("Import")
        // Import opens the file picker at once; the dialog only reviews the chosen file.
        c.waitForText("Import the Google Form", timeoutMs = 30_000)
        c.waitForText("$count rows will be imported.", timeoutMs = 60_000)
        c.clickButton("Import $count")
        c.waitForText("$count people were imported.", timeoutMs = 60_000)
        // The result stays until its cross closes it (no OK button since 15-dic): the organizer taps it again while it shows.
        for (attempt in 1..4) {
            if (!c.isOnScreen("$count people were imported.")) break
            c.settle()
            runCatching {
                c.onAllNodes(hasTestTag("dialogClose") and hasClickAction()).onLast()
                    .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            }
            runCatching { c.waitForNoText("$count people were imported.", timeoutMs = 10_000) }
        }
        c.waitForNoText("$count people were imported.", timeoutMs = 10_000)
        c.waitForText("With a place ($count)", timeoutMs = 60_000)
        log("$count people imported from the Google Form")
        // The rows with problems are imported too, marked in the list: the EMA number that the registry does not have
        // and the email with a typo. The shared email is no problem. The chip shows only them.
        c.waitForText("With problems (2)", timeoutMs = 60_000)
        clickTagged("registrations-filter-problems")
        showCard(byHand.getJSONObject("mistyped").getString("file"))
        showCard(byHand.getJSONObject("badEmail").getString("emaId"))
        // Only those two: the list of 2 cards has no other card, such as the one with the shared email.
        c.waitUntil(30_000) { c.onAllNodes(registrationCard(byHand.getJSONObject("sharedEmail").getString("emaId"))).fetchSemanticsNodes().isEmpty() }
        clickTagged("registrations-filter-problems")
        showCard(byHand.getJSONObject("sharedEmail").getString("emaId"))
        // Back up to the search, where Add a person is: the list scrolls to it, as to the settings at its top.
        showSetting("registrations-search")
        runCatching { c.onNode(hasTestTag("registrations-search")).performScrollTo() }
        log("the 2 rows with problems are in the list, marked, and the shared email is not a problem")
    }

    /**
     * Before the draw: the person whose EMA number is not in the registry has a place, so the draw is refused with
     * their name. The club admin chooses the right EMA player for that row and corrects the email with a typo, and
     * opens the registrations again for the export.
     */
    private fun drawRefusedUntilTheProblemsAreFixed() {
        val mistyped = byHand.getJSONObject("mistyped")
        val badEmail = byHand.getJSONObject("badEmail")
        showSetting("registrations-toggle-status")
        clickTagged("registrations-toggle-status")
        c.waitUntil(60_000) { textOf("registrations-status-value") == "Registrations closed" }
        c.clickLastButton("Make the draw")
        c.waitForText("Make the draw?", timeoutMs = 30_000)
        c.clickLastButton("Make the draw")
        c.waitForText("Some people with a place have no valid EMA number yet.", substring = true, timeoutMs = 60_000)
        c.waitForText(mistyped.getString("name"), substring = true)
        c.clickLastButton("Close")
        c.waitForNoText("Some people with a place have no valid EMA number yet.", substring = true, timeoutMs = 10_000)
        log("the draw is refused while ${mistyped.getString("file")} is not in the EMA registry")

        // The right person for the row: the edit dialog shows the problem and the number of the file.
        showCard(mistyped.getString("file"))
        c.onNode(registrationCard(mistyped.getString("file"))).tap()
        c.waitForText("The EMA number is not in the EMA registry.", timeoutMs = 30_000)
        clickTagged("registration-choose-ema")
        pickInTheEmaSearch(mistyped.getString("emaId"))
        c.clickLastButton("Save")
        // The registration now has the EMA number of the person, so its card has a new tag.
        showCard(mistyped.getString("emaId"))
        // The chip is at the top of the lazy list: far from the card it is not composed.
        c.waitUntil(60_000) {
            showSetting("registrations-filter-problems")
            c.isOnScreen("With problems (1)")
        }

        // The email with a typo.
        showCard(badEmail.getString("emaId"))
        c.onNode(registrationCard(badEmail.getString("emaId"))).tap()
        c.waitForText("The email is not valid.", timeoutMs = 30_000)
        c.field("Email").performTextReplacement(badEmail.getString("email"))
        c.clickLastButton("Save")
        c.waitUntil(60_000) { c.onAllNodes(hasTestTag("registrations-filter-problems")).fetchSemanticsNodes().isEmpty() }
        log("the right EMA player chosen for the row of ${mistyped.getString("file")} and the email corrected: no problems left")

        showSetting("registrations-toggle-status")
        clickTagged("registrations-toggle-status")
        c.waitUntil(60_000) { textOf("registrations-status-value") == "Registrations open" }
    }


    private fun registrationCard(emaId: String): SemanticsMatcher = hasTestTag("registration-$emaId")

    /** The list is lazy: it scrolls to the card of the person. */
    private fun showCard(emaId: String) {
        c.waitUntil(30_000) {
            if (c.onAllNodes(registrationCard(emaId)).fetchSemanticsNodes().isEmpty()) {
                runCatching { c.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(registrationCard(emaId)) }
            }
            c.onAllNodes(registrationCard(emaId)).fetchSemanticsNodes().isNotEmpty()
        }
        runCatching { c.onNode(registrationCard(emaId)).performScrollTo() }
    }

    private fun cardMenu(emaId: String, action: String) {
        showCard(emaId)
        c.onNode(hasContentDescription("More actions for", substring = true) and hasAnyAncestor(registrationCard(emaId))).tap()
        val item = hasText(action) and hasClickAction()
        c.waitUntil(10_000) { c.onAllNodes(item).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(item).onLast().tap()
    }

    /** The shared EMA search of the registration dialog: types the number and picks its suggestion. */
    private fun pickInTheEmaSearch(emaId: String) {
        val field = hasTestTag("registration-ema-search")
        c.waitUntil(30_000) { c.onAllNodes(field).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(field).onLast().performTextInput(emaId)
        val suggestion = hasTestTag("ema-suggestion-$emaId")
        c.waitUntil(30_000) { c.onAllNodes(suggestion).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(suggestion).onLast().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        c.waitForText(emaId, substring = true)
    }

    /** Add a person: the EMA player from the registry. The places are full, so the person goes to the waiting list. */
    private fun addAPersonByHand(emaId: String) {
        c.clickButton("Add a person")
        // The EMA player is found as you type, in the dialog itself (2026-12-02).
        pickInTheEmaSearch(emaId)
        c.clickLastButton("Save")
        // The summary at the top counts the waiting list: its section is further down the lazy list.
        waitForCounts(byHand.getJSONArray("form").length(), 1)
        log("a person added by hand goes to the waiting list: ${counts()}")
    }

    /** The player part: the player opens the tournament, registers (number 2 of the waiting list) and cancels. */
    private fun registerAndCancelInThePlayerApp(account: String) {
        c.signIn(account, password)
        val name = byHand.getString("name")
        // The app opens on In play when the account plays a tournament now (an earlier game day, for example), and
        // that tab leaves out this tournament: it is in the All tab. The app can switch to In play once the list has
        // loaded, after a first tap on All, so the tap is repeated. In All the search field finds the tournament
        // among many game days; scrolling the long list did not always compose it. The list of the app can come from
        // before the tournament existed: it refreshes every 5 minutes (PollSchedule.LIST_IDLE).
        c.waitForText("Mine", timeoutMs = 60_000)
        val card = hasText(name) and !hasSetTextAction()
        val found = runCatching {
            c.waitUntil(420_000) {
                if (c.onAllNodes(card).fetchSemanticsNodes().isNotEmpty()) return@waitUntil true
                // The tab comes before the dropdowns of the filters, whose value is "All" too.
                if (c.isOnScreen("In play")) runCatching { c.onAllNodes(hasText("All") and hasClickAction()).onFirst().performClick() }
                val search = c.onAllNodes(hasSetTextAction())
                if (search.fetchSemanticsNodes().isNotEmpty() && c.onAllNodes(hasSetTextAction() and hasText(name)).fetchSemanticsNodes().isEmpty()) {
                    runCatching { search.onFirst().performTextReplacement(name) }
                }
                c.onAllNodes(card).fetchSemanticsNodes().isNotEmpty()
            }
        }
        if (found.isFailure) {
            // What the server lists, and the top of the list (tabs and filters) for the screen of the failure report.
            val listed = runCatching { tournamentIdOf(name) }.isSuccess
            val message = "The player app does not show '$name'. The public list of the API ${if (listed) "has" else "does not have"} it."
            log(message)
            runCatching { c.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToIndex(0) }
            c.settle()
            throw AssertionError(message, found.exceptionOrNull())
        }
        // The Register button of the card opens the registrations of the tournament.
        val open = hasTestTag("tournament-register") and hasAnyAncestor(hasText(name))
        c.waitUntil(60_000) { c.onAllNodes(open).fetchSemanticsNodes().isNotEmpty() }
        runCatching { c.onNode(open).performScrollTo() }
        c.onNode(open).tap()
        c.waitForText("Registrations are open", timeoutMs = 60_000)
        c.clickButton("Register")
        c.waitUntil(30_000) { c.onAllNodes(hasTestTag("registration-submit") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        // The result of the registration, not the summary of the places ("1 on the waiting list") behind the form.
        val done = hasText("You are number", substring = true)
        for (attempt in 1..4) {
            if (c.onAllNodes(done).fetchSemanticsNodes().isNotEmpty()) break
            c.settle()
            runCatching {
                c.onNode(hasTestTag("registration-submit") and isEnabled())
                    .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            }
            runCatching { c.waitUntil(20_000) { c.onAllNodes(done).fetchSemanticsNodes().isNotEmpty() } }
        }
        c.waitUntil(30_000) { c.onAllNodes(done).fetchSemanticsNodes().isNotEmpty() }
        log("the player registered in the player app and is on the waiting list: ${counts()}")
        c.clickLastButton("Close")
        // The own registration is a card of its own with Edit beside its title (24-nov), which opens My registration.
        c.waitUntil(30_000) { c.onAllNodes(hasTestTag("registration-manage")).fetchSemanticsNodes().isNotEmpty() }
        clickTagged("registration-manage")
        c.waitUntil(30_000) { c.onAllNodes(hasTestTag("registration-cancel")).fetchSemanticsNodes().isNotEmpty() }
        c.onNode(hasTestTag("registration-cancel")).tap()
        c.waitForText("Cancel your registration?")
        c.clickButton("Cancel registration")
        c.waitForText("Register", timeoutMs = 60_000)
        c.waitUntil(60_000) { c.onAllNodes(hasTestTag("registration-manage")).fetchSemanticsNodes().isEmpty() }
        log("the player cancelled the registration in the player app: ${counts()}")
        c.clickButton("Back")
        // The search of the list is kept by the app: it is cleared, so later lists show every tournament.
        runCatching {
            c.waitUntil(30_000) { c.onAllNodes(hasSetTextAction() and hasText(name)).fetchSemanticsNodes().isNotEmpty() }
            c.onAllNodes(hasSetTextAction() and hasText(name)).onFirst().performTextClearance()
        }
    }

    /** The text of a node of the registrations by its test tag, or "" while it is not on the screen. */
    private fun textOf(tag: String): String = c.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes()
        .joinToString(" ") { node -> node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: "" }
        .replace("\n", " ")

    /** The counts of the tile of the places ("16 of 16 places taken", "1 on the waiting list · 0 with the email not confirmed yet"), for the log. */
    private fun counts(): String = "${textOf("registrations-places-value")} | ${textOf("registrations-waiting-value")}"

    /** Waits for the counts of the tile of the places, at the top of the list: it scrolls there first. */
    private fun waitForCounts(withAPlace: Int, waiting: Int) {
        val places = "$withAPlace of ${byHand.getInt("places")} places taken"
        c.waitUntil(60_000) {
            if (c.onAllNodes(hasTestTag("registrations-places-value"), useUnmergedTree = true).fetchSemanticsNodes().isEmpty()) {
                runCatching { c.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasTestTag("registrations-places-value")) }
            }
            textOf("registrations-places-value") == places && textOf("registrations-waiting-value").startsWith("$waiting on the waiting list")
        }
    }

    /**
     * A person with a place leaves: the club admin removes it, and the place goes by itself to the first of the waiting
     * list (docs/registrations.md, Waiting list). The person added by hand then has a place.
     */
    private fun removeAndGiveThePlace(removed: String, added: String) {
        val count = byHand.getJSONArray("form").length()
        c.waitUntil(60_000) { textOf("registrations-places-value").isNotEmpty() }
        log("the club admin opens the registrations again: ${counts()}")
        waitForCounts(count, 1)
        cardMenu(removed, "Remove")
        c.waitForText("Remove the registration?")
        c.clickLastButton("Remove")
        // Still every place taken and nobody waiting: the person of the waiting list has the place.
        waitForCounts(count, 0)
        showCard(added)
        log("a person removed, and the place went by itself to the waiting list: ${counts()}")
    }

    /**
     * The settings change on the screen: Change of the public link turns it into its field, and Save keeps the new
     * name. The link of the tile ends with it.
     */
    private fun changeTheLinkName() {
        val slug = byHand.getString("slug")
        showSetting("registrations-edit-link")
        clickTagged("registrations-edit-link")
        c.waitUntil(10_000) { c.onAllNodes(hasTestTag("registrations-slug-field")).fetchSemanticsNodes().isNotEmpty() }
        c.onNode(hasTestTag("registrations-slug-field")).performTextReplacement(slug)
        clickTagged("registrations-save-setting")
        c.waitUntil(60_000) { textOf("registrations-link-value").endsWith("/$slug") }
        log("the public link changed on the screen: ${textOf("registrations-link-value").substringAfterLast('/')}")
    }

    /**
     * Presses the button of a test tag by its click action. The focused buttons of the app put the tag on the box
     * around the button, so the click is the node with the tag or the first one inside it.
     */
    private fun clickTagged(tag: String) {
        val own = c.onAllNodes(hasTestTag(tag) and hasClickAction())
        val button = if (own.fetchSemanticsNodes().isNotEmpty()) own.onFirst() else c.onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag(tag))).onFirst()
        button.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
    }

    /** The settings are the first items of the lazy list: it scrolls back to them. */
    private fun showSetting(tag: String) {
        c.waitUntil(30_000) {
            if (c.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isEmpty()) {
                runCatching { c.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasTestTag(tag)) }
            }
            c.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /**
     * Export CSV saves the registrations in Downloads; the file goes back in the import as it is. Everybody is already
     * registered, so the preview imports nobody, and the organizer cancels.
     */
    private fun exportAndImportAgain() {
        // Downloads of MediaStore: Android 10 and later (the emulator of the game day is Android 14).
        check(android.os.Build.VERSION.SDK_INT >= 29) { "Export CSV needs Android 10 or later on the tablet" }
        val count = byHand.getJSONArray("form").length()
        val fileName = "registrations-${byHand.getString("shortName").lowercase()}"
        val before = exportedFiles(fileName).map { it.first }.toSet()
        c.clickButton("Export CSV")
        c.waitUntil(30_000) { exportedFiles(fileName).any { it.first !in before } }
        val uri = exportedFiles(fileName).first { it.first !in before }.second
        val text = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
            .openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
        val lines = text.removePrefix("\uFEFF").trimEnd().split("\r\n")
        check(lines.first().startsWith("Timestamp,Email,First name,Last name,EMA number")) { "The header of the export is ${lines.first()}" }
        val emaIds = lines.drop(1).map { it.split(",")[4] }
        check(emaIds.size == count) { "The export has ${emaIds.size} rows, not $count" }
        check(byHand.getString("added") in emaIds && byHand.getString("removed") !in emaIds) { "The export does not have the places of now" }
        check(lines.drop(1).all { ",With a place," in it }) { "The export has people without a place" }
        log("Export CSV: ${emaIds.size} people with a place in Downloads")
        pickNext(uri)
        c.clickButton("Import")
        // Import opens the file picker at once; the dialog only reviews the chosen file.
        c.waitForText("Import the Google Form", timeoutMs = 30_000)
        c.waitForText("$count rows will be imported.", timeoutMs = 60_000)
        // The file replaces the list: the review says how many registrations go away. Cancel keeps the list.
        c.waitForText("the $count people registered now are removed", substring = true, timeoutMs = 10_000)
        c.clickLastButton("Close")
        c.waitForNoText("Import the Google Form", timeoutMs = 10_000)
        log("the exported file goes back in the import: $count rows, replacing the $count people of the list")
    }

    /** The files of Downloads that the app saved with this name ("registrations-x.csv", "registrations-x (1).csv"). */
    @androidx.annotation.RequiresApi(29)
    private fun exportedFiles(fileName: String): List<Pair<Long, Uri>> {
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        val collection = android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val columns = arrayOf(android.provider.MediaStore.MediaColumns._ID)
        return resolver.query(collection, columns, "${android.provider.MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?", arrayOf("$fileName%"), null)
            ?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        add(id to android.content.ContentUris.withAppendedId(collection, id))
                    }
                }
            }.orEmpty()
    }

    private fun closeAndMakeTheDraw() {
        showSetting("registrations-toggle-status")
        clickTagged("registrations-toggle-status")
        c.waitUntil(60_000) { textOf("registrations-status-value") == "Registrations closed" }
        c.clickLastButton("Make the draw")
        c.waitForText("Make the draw?", timeoutMs = 30_000)
        c.clickLastButton("Make the draw")
        // The app computes the draw, the server writes it, and the tournament opens on its players.
        c.waitForTournamentScreenOr("Tournament players", timeoutMs = 300_000)
        log("registrations closed and draw made by the club admin")
    }

    private fun isDropdownList() = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.DropdownList)

    /**
     * Opens the select by its click action and picks the option of its menu. The screen behind can have a node with
     * the same text (the filter chip "Club Admin" of Users), so the option is one that the open menu added.
     */
    private fun chooseInSelect(label: String, option: String) {
        val choice = hasText(option) and hasClickAction() and !hasSetTextAction() and !isDropdownList()
        val behind = c.onAllNodes(choice).fetchSemanticsNodes().size
        for (attempt in 1..4) {
            c.settle()
            runCatching { c.selectField(label).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) }
            val opened = runCatching { c.waitUntil(10_000) { c.onAllNodes(choice).fetchSemanticsNodes().size > behind } }.isSuccess
            if (opened) break
        }
        c.waitUntil(10_000) { c.onAllNodes(choice).fetchSemanticsNodes().size > behind }
        c.onAllNodes(choice).onLast().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        c.waitUntil(10_000) { c.onAllNodes(hasText(option) and isDropdownList()).fetchSemanticsNodes().isNotEmpty() }
    }

    // The form: the app computes the draw of the tournament.

    /** Sets a switch of the form to on or off. A switch is either the toggle of its label or a switch next to it. */
    private fun setSwitch(label: String, on: Boolean) {
        val own = hasText(label) and isToggleable()
        val next = isToggleable() and hasAnySibling(hasText(label))
        val nodes = c.onAllNodes(own).fetchSemanticsNodes().ifEmpty { c.onAllNodes(next).fetchSemanticsNodes() }
        val matcher = if (c.onAllNodes(own).fetchSemanticsNodes().isNotEmpty()) own else next
        check(nodes.isNotEmpty()) { "The form has no switch $label" }
        val state = nodes.last().config.getOrNull(SemanticsProperties.ToggleableState)
        val isOn = state == androidx.compose.ui.state.ToggleableState.On
        // By its click action: after the Timer window a tap can be refused ("Failed to inject touch input").
        if (isOn != on) {
            c.onAllNodes(matcher).onLast().apply { runCatching { performScrollTo() } }
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        }
    }

    private fun createTheTournamentWithTheForm() {
        if (c.isOnScreen("New user")) c.clickButton("Back")
        c.waitForText("New tournament", timeoutMs = 60_000)
        c.clickButton("New tournament")
        c.waitForText("Short name")
        c.field("Name").performTextInput(plan.getString("name"))
        c.field("Short name").performTextInput(plan.getString("shortName"))
        // Corners: the tournament starts with a table more, and the organizer takes it out before the first hand.
        c.field("Players").performTextReplacement(plan.optInt("createWith", plan.getInt("players")).toString())
        c.field("Rounds").performTextReplacement(plan.getInt("rounds").toString())
        setSwitch("Teams", plan.getBoolean("isTeams"))
        setSwitch("Highest hands", plan.getBoolean("countBestHands"))
        setSwitch("Chicken hands", plan.getBoolean("countChickenHands"))
        // The prizes of 1 December go with the best hands: what the winner of a hand gets paid, and the best tables.
        setSwitch("Biggest payouts", plan.getBoolean("countBestHands"))
        setSwitch("Best table scores", plan.getBoolean("countBestHands"))
        c.field("Match duration (minutes)").performTextReplacement(plan.getInt("matchDurationMinutes").toString())
        // The extra time shows once the switch is on. The form has more switches now (Open registrations): the switch
        // is set to on by its state, not tapped blindly.
        setSwitch("Finish the hand in play", true)
        c.waitForText("Extra time (minutes)", timeoutMs = 10_000)
        c.field("Extra time (minutes)").performTextReplacement(plan.getInt("matchExtraMinutes").toString())
        c.clickLastButton("Organizers")
        chooseInSelect("Main organizer", ORGANIZATION)
        c.clickLastButton("Venue")
        chooseCountry("Spain")
        c.field("City").performTextInput("Madrid")
        c.field("Venue name").performTextInput("Game day")
        c.field("Address").performTextInput("Calle Mayor 1, Madrid")
        c.field("Contact email").performTextInput(slots.first().email.replace(Regex("\\+[^@]*"), ""))
        c.clickLastButton("Schedule")
        val rounds = plan.getInt("rounds")
        c.waitForText("Round $rounds")
        val schedules = plan.getJSONArray("roundSchedules")
        val dates = c.onAllNodes(hasSetTextAction() and hasText("Date"))
        val times = c.onAllNodes(hasSetTextAction() and hasText("Start"))
        repeat(rounds) { index ->
            val schedule = schedules.getJSONObject(index)
            val (year, month, day) = schedule.getString("date").split("-")
            dates[index].performTextReplacement("$day/$month/$year")
            times[index].performTextReplacement(schedule.getString("startTime"))
        }
        c.clickLastButton("General")
        c.clickButton("Create")
        // The app computes the draw, and then it opens the players of the new tournament. A big draw takes a while.
        c.waitForText("Tournament players", timeoutMs = 600_000)
        log("tournament created")
    }

    /**
     * Corners only (plan.createWith): last minute withdrawals and arrivals. Before the first hand the organizer opens
     * Number of players in Players twice: it marks the 8 empty slots at the end (2 tables leave), and then adds a table
     * back (4 new empty places after the highest number). Each change is a new draw, confirmed in its red dialog
     * (docs/player-count-change.md). The report checks the last draw of the server.
     */
    private fun changeTheNumberOfPlayers() {
        val case = (0 until plan.getJSONArray("cornerCases").length()).map { plan.getJSONArray("cornerCases").getJSONObject(it) }
            .first { it.getString("kind") == "player-count" }
        val from = case.getInt("from")
        val via = case.optInt("via", case.getInt("to"))
        val to = case.getInt("to")
        takeOutTables(from, via)
        if (to > via) addTables(via, to)
    }

    private fun openTheNumberOfPlayers(now: Int) {
        c.clickButton("Number of players")
        // Its own screen, by steps: the organizer marks who leaves, or adds tables, and the screen counts them.
        c.waitForText("Who leaves or comes", timeoutMs = 60_000)
        c.waitForText("Now: $now players, ${now / 4} tables per round.", timeoutMs = 60_000)
    }

    private fun confirmTheNewDraw(from: Int, to: Int) {
        c.clickButton("Continue")
        // The step Teams shows only when a team stays incomplete (PlayerCountForm.needsTeams). Whole teams leave or
        // come here, so the screen goes straight to the review; if it shows, every team has 4.
        c.waitForAnyText("Make a new draw?", "Every team has 4 players.", timeoutMs = 30_000)
        if (plan.getBoolean("isTeams") && c.isOnScreen("Every team has 4 players.")) clickTagged("playerCountTeamsContinue")
        c.waitForText("Make a new draw?", timeoutMs = 30_000)
        c.waitForText("From $from to $to players")
        c.clickButton("Make the new draw")
        // The last word, in a short red dialog: it cannot be undone.
        c.waitForText("This cannot be undone.", substring = true)
        c.clickLastButton("Make the new draw")
        // The app computes the new draw, and the server saves it.
        c.waitForText("The tournament now has $to players and a new draw.", timeoutMs = 600_000)
        c.clickLastButton("Close")
        // Close goes back to Players.
        c.waitForNoText("The tournament now has $to players and a new draw.")
    }

    private fun takeOutTables(from: Int, to: Int) {
        openTheNumberOfPlayers(from)
        // People are marked, also in a team tournament (Ernesto, 24-nov): the empty slots to+1..from. With teams they are
        // the last teams, so no team stays incomplete and the bots of the plan keep their slots.
        c.waitForText("Who leaves?")
        val tags = (to + 1..from).map { "playerCountSlot-$it" }
        tags.forEach { tag ->
            // The list composes only the lines in view: it scrolls to the line first.
            runCatching { c.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasTestTag(tag)) }
            c.onNode(hasTestTag(tag)).tap()
        }
        // The count is above the list, out of view after the last lines.
        runCatching { c.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasTestTag("playerCountChosen")) }
        c.waitForText("Marked: ${from - to}. Tables that leave: ${(from - to) / 4}.")
        confirmTheNewDraw(from, to)
        log("${(from - to) / 4} tables taken out: $from to $to players, new draw")
    }

    private fun addTables(from: Int, to: Int) {
        openTheNumberOfPlayers(from)
        c.waitForText("Who comes?")
        repeat((to - from) / 4) { clickTagged("playerCountMore") }
        c.waitForText("Tables added: ${(to - from) / 4}")
        // No registrations here, so no waiting list: the new places stay empty until the import of Players fills them.
        if (plan.getBoolean("isTeams")) {
            // Texts with a count use plurals (e4d541bd): one table is "1 new team ... assign it".
            val teams = (to - from) / 4
            c.waitForText(if (teams == 1) "1 new team, empty until you assign it in Teams." else "$teams new teams, empty until you assign them in Teams.")
        } else {
            c.waitForText("${to - from} new places, empty until you assign them in Players.")
        }
        confirmTheNewDraw(from, to)
        log("${(to - from) / 4} tables added: $from to $to players, new draw")
    }

    /**
     * Corners only, during the tournament (plan.cornerCases kind player-leave, Ernesto, 1-dic): once round 1 has a hand,
     * four people leave. Without teams, the players of one table of round 1 ([table] of the case, no other case of
     * round 1 needs them later); with teams, a whole team with nobody at the late table or at the tie table, so no team
     * stays incomplete. The organizer marks them in Number of players, keeps their results, sends no emails and
     * confirms: rounds 2 and 3 are drawn again without them, and they stay in the rankings struck through. The report
     * checks the draw and the withdrawal.
     */
    private fun fourPeopleLeave(tournamentId: String, round: Int, tables: org.json.JSONArray) {
        val cases = plan.optJSONArray("cornerCases") ?: return
        val item = (0 until cases.length()).map { cases.getJSONObject(it) }.firstOrNull { it.getString("kind") == "player-leave" } ?: return
        fun playersOf(table: Int): List<Int> = (0 until tables.length()).map { tables.getJSONObject(it) }
            .firstOrNull { it.getInt("tableId") == table }?.optJSONArray("playerIds")?.let { ids -> (0 until ids.length()).map { ids.getInt(it) } }.orEmpty()
        val leaving = if (plan.getBoolean("isTeams")) {
            val avoid = (playersOf(3) + playersOf(7)).toSet()
            val all = plan.getJSONArray("slots").let { list -> (0 until list.length()).map { list.getJSONObject(it) } }
            val late = playersOf(3).toSet()
            val teams = all.groupBy { it.getInt("team") }.entries.sortedByDescending { it.key }
            // The draw can leave no team away from both tables (game day 2-dic): then one away from the late table, with
            // the fewest people at the tie table.
            val team = teams.firstOrNull { (_, members) -> members.none { it.getInt("slot") in avoid } }
                ?: teams.filter { (_, members) -> members.none { it.getInt("slot") in late } }
                    .minBy { (_, members) -> members.count { it.getInt("slot") in avoid } }
                    .also { log("no team is away from tables 3 and 7: team ${it.key} leaves, away from table 3") }
            team.value.map { it.getInt("slot") }
        } else {
            playersOf(item.getInt("table"))
        }
        check(leaving.size == 4) { "No 4 people to leave in round $round: $leaving" }
        c.clickButton("Number of players")
        c.waitForText("The tournament is in play.", substring = true, timeoutMs = 60_000)
        leaving.forEach { slot ->
            val tag = "playerCountSlot-$slot"
            runCatching { c.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasTestTag(tag)) }
            c.onNode(hasTestTag(tag)).tap()
        }
        runCatching { c.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasTestTag("playerCountChosen")) }
        c.waitForText("Marked: 4. Tables that leave: 1.")
        c.clickButton("Continue")
        c.waitForText("Make a new draw?", timeoutMs = 30_000)
        // The room is at the venue: no emails, the Done step reminds to tell it.
        clickTagged("playerCountSendEmails-false")
        c.clickButton("Make the new draw")
        c.waitForText("This cannot be undone.", substring = true)
        c.clickLastButton("Make the new draw")
        c.waitForText("have a new draw.", substring = true, timeoutMs = 600_000)
        c.waitForText("Nobody got an email: tell the room.", substring = true)
        c.clickLastButton("Close")
        c.waitForText("Tournament players", timeoutMs = 60_000)
        log("during round $round, ${leaving.joinToString()} left: rounds ${round + 1} to ${plan.getInt("rounds")} drawn again without them")
    }

    private fun chooseCountry(name: String) {
        c.selectField("Country").tap()
        // The menu lists every country and composes only the first ones. Its search field finds the country.
        c.waitUntil(10_000) { c.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(hasSetTextAction()).onLast().performTextInput(name)
        val option = hasText(name) and hasClickAction() and !hasSetTextAction() and !isDropdownList()
        c.waitUntil(5_000) { c.onAllNodes(option).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(option).onLast().tap()
        c.waitUntil(5_000) { c.onAllNodes(hasText(name) and isDropdownList()).fetchSemanticsNodes().isNotEmpty() }
    }

    // The import: first a file with the mistakes of a hurried organizer, then the right file.

    private fun importThePlayers() {
        pickNext("players-errors.csv")
        c.clickButton("Import")
        c.waitForText("Import players from a file", timeoutMs = 60_000)
        // The preview marks the cells with mistakes and counts them in its summary line.
        c.waitForText("· Errors: ", substring = true, timeoutMs = 60_000)
        check(c.onAllNodes(hasText("· Errors: 0 ·", substring = true)).fetchSemanticsNodes().isEmpty()) { "The preview found no mistakes in the file with mistakes" }
        log("the file with mistakes shows its errors")
        pickNext("players.csv")
        // The file with mistakes has as many rows as the right one: the preview changed when its errors are gone. The
        // button is at the end of the dialog, under the preview, and a tap there could be lost (game day 2-dic).
        val imported = slots.count { it.via == "import" }
        val noErrors = hasText("· Errors: 0 ·", substring = true)
        for (attempt in 1..3) {
            c.scrollListTo("Choose another file")
            c.onAllNodes(hasText("Choose another file") and hasClickAction()).onLast()
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            if (runCatching { c.waitUntil(30_000) { c.onAllNodes(noErrors).fetchSemanticsNodes().isNotEmpty() } }.isSuccess) break
        }
        c.waitForText("Players: $imported ·", substring = true, timeoutMs = 60_000)
        c.waitForText("· Errors: 0 ·", substring = true)
        // The buttons are at the end of the dialog, under the preview (2026-12-01).
        c.scrollListTo("Import ($imported)")
        c.onAllNodes(hasText("Import ($imported)") and hasClickAction()).onLast()
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        // The app asks before it replaces players. A new tournament has none, so the import goes on at once.
        c.waitForAnyText("Replace all players?", "Import finished", timeoutMs = 120_000)
        if (c.isOnScreen("Replace all players?")) c.clickButton("Replace")
        c.waitForText("Import finished", timeoutMs = 120_000)
        c.waitForText("Players saved: $imported")
        // The list reloads behind the dialog when the import ends: a tap during that reload can be lost, so the
        // organizer looks again and closes the dialog until it is gone.
        repeat(3) {
            if (c.isOnScreen("Import finished")) c.clickLastButton("Close")
            runCatching { c.waitForNoText("Import finished", timeoutMs = 10_000) }
        }
        c.waitForNoText("Import finished")
        log("$imported players imported")
    }

    // By hand: the organizer finds the player in the EMA registry and assigns the slot.

    private fun assignByHand(slot: Slot) {
        openAssignDialogOf(slot.slot)
        // The shared search of the EMA registry, as in every EMA number field (2026-12-02).
        c.onAllNodes(hasTestTag("assign-ema-search")).onLast().performTextInput(slot.emaId)
        val suggestion = hasTestTag("ema-suggestion-${slot.emaId}")
        c.waitUntil(20_000) { c.onAllNodes(suggestion).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(suggestion).onLast().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        c.waitForNoText("ASSIGN EMA PLAYER TO PLAYER ${slot.slot}")
        log("slot ${slot.slot} assigned by hand")
    }

    /**
     * The empty slots have an Assign button each. The list is lazy: it scrolls to the row of the slot (its ID), and the
     * Assign button on the line of that ID is the one of the slot. With many free slots (large, game day 3-dic) the
     * first Assign button composed can be another slot's: a dialog of another slot is cancelled and the row looked for again.
     */
    private fun openAssignDialogOf(slot: Int) {
        val title = "ASSIGN EMA PLAYER TO PLAYER $slot"
        fun anyAssignDialog() = c.onAllNodes(hasText("ASSIGN EMA PLAYER TO PLAYER", substring = true)).fetchSemanticsNodes().isNotEmpty()
        val button = hasText("Assign") and hasClickAction()
        c.scrollListTo("Assign")
        repeat(4) { attempt ->
            if (c.isOnScreen(title)) return
            if (anyAssignDialog()) {
                log("assign: another slot's dialog opened, attempt $attempt")
                c.clickLastButton("Close")
                runCatching { c.waitUntil(10_000) { !anyAssignDialog() } }
            }
            // The row of the slot: its ID, exactly, then the Assign button nearest to it on the screen.
            val rowId = hasText("$slot")
            if (attempt > 0) {
                c.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().indices.forEach { index ->
                    runCatching { c.onAllNodes(hasScrollToNodeAction())[index].performScrollToNode(rowId) }
                }
            }
            c.waitForIdle()
            val ids = c.onAllNodes(rowId, useUnmergedTree = true).fetchSemanticsNodes()
            val buttons = c.onAllNodes(button).fetchSemanticsNodes()
            val target = ids.flatMap { node -> buttons.map { it to kotlin.math.abs(it.boundsInRoot.center.y - node.boundsInRoot.center.y) } }
                .minByOrNull { it.second }?.first
            // The first time, the first Assign button: the free slots are the last rows, in the order of the plan.
            if (attempt == 0) {
                c.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().indices.forEach { index ->
                    runCatching { c.onAllNodes(hasScrollToNodeAction())[index].performScrollToNode(button) }
                }
                c.waitForIdle()
                runCatching { c.onAllNodes(button).onFirst().tap() }
            } else if (target != null) {
                runCatching {
                    c.onAllNodes(button).fetchSemanticsNodes().indexOfFirst { it.id == target.id }.takeIf { it >= 0 }?.let { index ->
                        c.onAllNodes(button)[index].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                    }
                }
            } else {
                c.onAllNodes(button).onFirst().tap()
            }
            runCatching { c.waitUntil(10_000) { anyAssignDialog() } }
        }
        c.waitForText(title)
    }

    // The invitations: one email to every player. The players without an account get one, the others a reminder.
    // They go out from the selection of the players list: Invite first, then Remind.

    private fun selectEveryPlayer() {
        c.waitForText("Select all shown (${slots.size})", timeoutMs = 60_000)
        c.clickButton("Select all shown (${slots.size})")
        // The head no longer says how many are selected (16-dic-2026): the box of the head is ticked.
        val ticked = hasContentDescription("Select all shown (${slots.size})") and
            SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On)
        c.waitUntil(60_000) { c.onAllNodes(ticked).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun sendTheInvitations() {
        val invited = slots.count { !it.accountBefore }
        // The reminders go first: once the invitations create the accounts, Remind counts every player selected.
        val reminded = slots.size - invited
        if (reminded > 0) {
            selectEveryPlayer()
            c.clickButton("Remind ($reminded)")
            c.clickButton("Send $reminded emails")
            c.waitForText("Done", timeoutMs = 300_000)
            c.waitForText("Reminded")
            c.clickLastButton("Close")
        }
        if (invited > 0) {
            selectEveryPlayer()
            c.clickButton("Invite ($invited)")
            c.clickButton("Send $invited emails")
            // The slots assigned by hand have no email yet, unless the person had an account before.
            val manual = slots.filter { it.via == "manual" && !it.accountBefore }
            // The slots chosen in the EMA search can come with the email of the person already (2026-12-02): then the
            // app asks for none.
            if (manual.isNotEmpty()) c.waitForAnyText("Emails are missing", "Done", timeoutMs = 300_000)
            if (manual.isNotEmpty() && c.isOnScreen("Emails are missing")) {
                manual.forEach { slot ->
                    val field = hasSetTextAction() and hasText("${slot.slot} · ", substring = true)
                    // The list of the dialog is lazy: a field further down exists once the list scrolls to it, and a scroll
                    // can compose it again as a new node. The editor looks for it again and types the whole email again.
                    var typed: Result<Unit> = Result.failure(IllegalStateException("not typed"))
                    for (attempt in 1..5) {
                        if (c.onAllNodes(field).fetchSemanticsNodes().isEmpty()) {
                            runCatching { c.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(field) }
                            c.waitForIdle()
                        }
                        typed = runCatching {
                            c.onAllNodes(field).onLast().apply { runCatching { performScrollTo() } }
                            c.waitForIdle()
                            c.onAllNodes(field).onLast().performTextReplacement(slot.email)
                        }
                        if (typed.isSuccess) break
                        log("the email field of slot ${slot.slot} moved while typing, attempt $attempt")
                    }
                    typed.getOrThrow()
                }
                // The buttons are at the end of the dialog, under the list of the emails (2026-12-01).
                c.scrollListTo("Send (${manual.size})")
                c.onAllNodes(hasText("Send (${manual.size})") and hasClickAction()).onLast()
                    .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            }
            c.waitForText("Done", timeoutMs = 300_000)
            // The summary has one section for each outcome: its title, then its count.
            c.waitForText("Invited", timeoutMs = 60_000)
            check(c.onAllNodes(hasText("$invited")).fetchSemanticsNodes().isNotEmpty()) { "The summary does not count $invited invited players." }
            c.clickLastButton("Close")
        }
        log("invitations sent: $invited new accounts, $reminded reminders")
    }

    // The rounds: Play on the Timer, then the tables that stay open after the time are closed by the organizer.

    private fun play() {
        app.launch()
        c.signIn(email, password)
        c.waitForAnyText("Manager app", PROFILE_BUTTON, timeoutMs = 60_000)
        if (c.isOnScreen("What do you want to open?")) c.clickButton("Manager app")
        val name = plan.getString("name")
        c.openTournament(name)
        c.waitForTournamentScreen(timeoutMs = 60_000)
        val tournamentId = tournamentIdOf(name)
        val rounds = plan.getInt("rounds")
        val minutes = plan.getInt("matchDurationMinutes") + plan.getInt("matchExtraMinutes")
        for (round in 1..rounds) {
            startRoundOnTheTimer(tournamentId, round)
            log("round $round: Play")
            if (round > 1) closeOpenTablesOfEndedRounds(tournamentId, round - 1)
            substituteALatePlayer(tournamentId, round)
            correctTheHands(tournamentId, round)
            typeTheManualTotals(tournamentId, round)
            // A round stopped in Round control keeps a table opened again: the Play of the next round closes it.
            if (playTheClock(tournamentId, round)) continue
            val deadline = System.currentTimeMillis() + (minutes + 2) * 60_000L
            while (System.currentTimeMillis() < deadline && openTables(tournamentId, round) > 0) idle(30_000)
            log("round $round: ${openTables(tournamentId, round)} tables open at the end")
        }
        // The last round has no next round: its clock with the extra time is over, so its open tables show in the review.
        closeOpenTablesOfEndedRounds(tournamentId, rounds)
        revealTheResults(tournamentId)
        log("play done")
    }

    /**
     * The prize giving: a new tournament hides the results of its last round from the players and the public (Ernesto,
     * 2026-11-30). Once the last round is over, the organizer presses Reveal results in Round control and confirms, so
     * the public, the rankings and the checks see every table again.
     */
    private fun revealTheResults(tournamentId: String) {
        fun visibility() = E2eApi.call("GET", "/public/tournaments/$tournamentId").json()
        val before = visibility()
        if (before.isNull("hideResultsFromRound") || before.optBoolean("resultsRevealed")) {
            log("results: nothing hidden")
            return
        }
        openRoundControl(plan.getInt("rounds"))
        // By the click action, as in HiddenResultsTest: a touch on the amber notice can be lost (game day 3-dic).
        val reveal = hasText("Reveal results", ignoreCase = true) and hasClickAction()
        for (attempt in 1..3) {
            runCatching { dismissTableUpdated() }
            runCatching { c.scrollListTo("Reveal results") }
            runCatching { c.onAllNodes(reveal).onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) }
            if (runCatching { c.waitForText("Reveal the results?", timeoutMs = 15_000) }.isSuccess) break
            log("results: Reveal results opened no dialog, attempt $attempt")
        }
        c.waitForText("Reveal the results?", timeoutMs = 15_000)
        // The confirm button of the dialog has the same text as the button under it: the one in the dialog.
        c.onAllNodes(reveal and hasAnyAncestor(isDialog())).onFirst()
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        val until = System.currentTimeMillis() + 120_000
        while (!visibility().optBoolean("resultsRevealed")) {
            check(System.currentTimeMillis() < until) { "The results were not revealed" }
            idle(5_000)
        }
        log("results revealed")
        backToTheTournament()
    }

    // The corner cases of the clock (corners, round 2): the organizer pauses and resumes the clock in Round control, gives
    // more time and takes some back with Set time, tries to start the next round too early (refused: one round at a
    // time), stops the round before its end and opens a table of it again. The bots play on meanwhile.

    private fun cornerCase(kind: String, round: Int): JSONObject? {
        val cases = plan.optJSONArray("cornerCases") ?: return null
        return (0 until cases.length()).map { cases.getJSONObject(it) }.firstOrNull { it.getString("kind") == kind && it.getInt("round") == round }
    }

    private fun clockOf(tournamentId: String, round: Int): JSONObject? {
        val reply = runCatching { E2eApi.call("GET", "/public/tournaments/$tournamentId/round-clocks") }.getOrNull()
        if (reply?.status != 200) return null
        val clocks = reply.json().getJSONArray("roundClocks")
        return (0 until clocks.length()).map { clocks.getJSONObject(it) }.firstOrNull { it.getInt("roundId") == round }
    }

    /** The play time of the round in ms: the time of the clock, without its pauses. */
    private fun playedMs(clock: JSONObject): Long {
        val now = if (clock.isNull("pausedAtMs")) System.currentTimeMillis() else clock.getLong("pausedAtMs")
        return now - clock.getLong("startedAtMs") - clock.optLong("pausedMs")
    }

    private fun waitForPlayTime(tournamentId: String, round: Int, minutes: Double) {
        val target = (minutes * 60_000).toLong()
        while (true) {
            val clock = checkNotNull(clockOf(tournamentId, round)) { "Round $round has no clock" }
            val left = target - playedMs(clock)
            if (left <= 0) return
            idle(minOf(left, 15_000))
        }
    }

    private fun waitForClock(tournamentId: String, round: Int, what: String, test: (JSONObject) -> Boolean) {
        val until = System.currentTimeMillis() + 60_000
        while (true) {
            val clock = clockOf(tournamentId, round)
            if (clock != null && test(clock)) return
            check(System.currentTimeMillis() < until) { "Round $round: the clock did not $what: $clock" }
            idle(2_000)
        }
    }

    private fun openRoundControl(round: Int) {
        // The tab of the round, then the fold of Round control under it (Ernesto, 2026-11-30). Its clock card shows the
        // time and opens Timer control (UX review, 5-dic-2026).
        c.goToRound(round)
        c.openRoundControl()
        c.waitUntil(60_000) { c.onAllNodesWithTag("round_control_open_clock").fetchSemanticsNodes().isNotEmpty() }
    }

    /**
     * The clock of the round, which lives in Timer control since 5-dic-2026: the button of the clock card in Round
     * control opens it on the round.
     */
    private fun openTheClock(round: Int) {
        openRoundControl(round)
        dismissTableUpdated()
        c.onNodeWithTag("round_control_open_clock").apply { runCatching { performScrollTo() } }
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        c.waitForText("Timer control", timeoutMs = 60_000)
        c.waitForText("Set time", timeoutMs = 60_000)
    }

    /** Returns true when the round ended with Stop: its table opened again waits for the Play of the next round. */
    private fun playTheClock(tournamentId: String, round: Int): Boolean {
        val pause = cornerCase("pause", round)
        val setTime = cornerCase("set-time", round)
        val overlap = cornerCase("overlap", round + 1)
        val stop = cornerCase("stop", round)
        val reopen = cornerCase("reopen", round)
        if (pause == null && setTime == null && overlap == null && stop == null) return false
        if (pause != null || setTime != null) openTheClock(round)
        if (pause != null) {
            waitForPlayTime(tournamentId, round, pause.getDouble("atMinutes"))
            dismissTableUpdated()
            c.clickButton("Pause timer")
            waitForClock(tournamentId, round, "pause") { !it.isNull("pausedAtMs") }
            log("round $round: the clock is paused")
            idle(pause.getInt("seconds") * 1_000L)
            dismissTableUpdated()
            c.clickButton("Resume")
            waitForClock(tournamentId, round, "resume") { it.isNull("pausedAtMs") }
            log("round $round: the clock runs again after ${pause.getInt("seconds")} s")
        }
        val steps = setTime?.getJSONArray("steps")
        for (index in 0 until (steps?.length() ?: 0)) {
            val step = steps!!.getJSONObject(index)
            waitForPlayTime(tournamentId, round, step.getDouble("atMinutes"))
            val clock = checkNotNull(clockOf(tournamentId, round))
            val remainingMs = plan.getInt("matchDurationMinutes") * 60_000L + clock.optLong("adjustMs") - playedMs(clock)
            // The dialog shows the remaining time in whole minutes, rounded up: the organizer adds or takes away from it.
            val minutes = (remainingMs + 59_999) / 60_000 + step.getInt("change")
            // The message of a table changed by a player can be open under the dialog, or come while typing (game day
            // 2-dic): the organizer closes it and types again.
            dismissTableUpdated()
            c.clickButton("Set time")
            c.waitForText("Remaining time")
            val minutesField = hasSetTextAction() and hasAnyAncestor(isDialog())
            for (attempt in 1..3) {
                val typed = runCatching { c.onAllNodes(minutesField).onLast().performTextReplacement(minutes.toString()) }
                if (typed.isSuccess) break
                if (attempt == 3) typed.getOrThrow()
                c.waitForIdle()
                Thread.sleep(500)
            }
            c.clickLastButton("Set")
            val before = clock.optLong("adjustMs")
            waitForClock(tournamentId, round, "take the new time") { it.optLong("adjustMs") != before }
            log("round $round: Set time to $minutes minutes (${if (step.getInt("change") > 0) "+" else ""}${step.getInt("change")})")
        }
        if (pause != null || setTime != null) backToTheTournament()
        if (overlap != null) {
            waitForPlayTime(tournamentId, round, overlap.getDouble("atMinutes"))
            // The next round cannot start while this one plays: its clock card in Round control says why (2026-11-29),
            // and the server has no clock for it.
            dismissTableUpdated()
            openRoundControl(round + 1)
            c.waitForText("Round $round is in play.", substring = true, timeoutMs = 30_000)
            check(clockOf(tournamentId, round + 1) == null) { "Round ${round + 1} started while round $round played" }
            log("round ${round + 1}: Start off while round $round plays")
            c.goToRound(round)
        }
        if (stop != null) {
            waitForPlayTime(tournamentId, round, stop.getDouble("atMinutes"))
            openTheClock(round)
            dismissTableUpdated()
            c.clickButton("Stop the round")
            c.waitForText("Stop the round?")
            dismissTableUpdated()
            c.clickLastButton("Stop")
            val extraMs = plan.getInt("matchExtraMinutes") * 60_000L
            waitForClock(tournamentId, round, "stop") { playedMs(it) >= plan.getInt("matchDurationMinutes") * 60_000L + it.optLong("adjustMs") + extraMs - 1_000 }
            backToTheTournament()
            // The server closes the tables with hands at once.
            val until = System.currentTimeMillis() + 180_000
            while (System.currentTimeMillis() < until && openTables(tournamentId, round) > 0) idle(5_000)
            log("round $round: stopped, ${openTables(tournamentId, round)} tables open")
        }
        if (reopen != null) {
            // A table with a problem: the organizer opens it again. The Play of the next round offers to close it.
            openRoundControl(round)
            val table = reopen.getInt("table")
            // The Stop closes the tables, and their message can cover the screen (game day 2-dic): the organizer closes
            // it and presses In play by its click action, again until the server has the table open.
            val until = System.currentTimeMillis() + 90_000
            var pressedAt = 0L
            while (tableData(tournamentId, round, table)?.optJSONObject("table")?.optBoolean("isCompleted") != false) {
                check(System.currentTimeMillis() < until) { "Table $table of round $round did not open again" }
                if (System.currentTimeMillis() - pressedAt > 15_000) {
                    runCatching { dismissTableUpdated() }
                    // The marks of each table are in the dialog of Manage tables (audit 16-dic: no whole list in a card).
                    if (c.onAllNodes(hasTestTag("table_${table}_in_play")).fetchSemanticsNodes().isEmpty()) {
                        runCatching {
                            c.onNodeWithTag("round_control_open_tables").apply { runCatching { performScrollTo() } }
                                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                            c.waitUntil(30_000) { c.onAllNodes(hasTestTag("table_${table}_in_play")).fetchSemanticsNodes().isNotEmpty() }
                        }
                    }
                    runCatching {
                        c.onNodeWithTag("table_${table}_in_play").apply { runCatching { performScrollTo() } }
                            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                    }
                    pressedAt = System.currentTimeMillis()
                }
                idle(2_000)
            }
            log("round $round: table $table is open again")
            if (c.onAllNodes(hasTestTag("round_control_tables_dialog")).fetchSemanticsNodes().isNotEmpty()) {
                runCatching {
                    c.onAllNodes(hasTestTag("dialogClose") and hasClickAction()).onLast()
                        .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                }
                c.waitForIdle()
            }
        }
        backToTheTournament()
        return stop != null
    }

    // The corner cases of the editor: a player calls the organization, and the editor deletes or corrects a hand in the
    // table editor while the table goes on playing. The bots of the table see it, and write a deleted hand again.

    private fun correctTheHands(tournamentId: String, round: Int) {
        val cases = plan.optJSONArray("cornerCases") ?: return
        for (index in 0 until cases.length()) {
            val item = cases.getJSONObject(index)
            if (item.getInt("round") != round || item.getString("kind") !in setOf("delete", "edit")) continue
            val table = item.getInt("table")
            // The player calls when the table has played a few hands.
            val deadline = System.currentTimeMillis() + 8 * 60_000L
            var hands = doneHands(tournamentId, round, table)
            while (hands.size < item.getInt("minHands") && System.currentTimeMillis() < deadline) {
                idle(10_000)
                hands = doneHands(tournamentId, round, table)
            }
            check(hands.size >= item.getInt("minHands")) { "Table $round-$table played only ${hands.size} hands" }
            // A correction changes the score of a won hand: a draw has no score to correct (with one it is no longer a
            // valid hand, and the player writes it again). The last hand is waited for until it is a won hand, and an
            // older one is the nearest won hand before it.
            val won = { hand: JSONObject -> hand.optString("playerWinnerId").isNotBlank() }
            if (item.getString("kind") == "edit" && item.getString("which") == "last") {
                while (!won(hands.maxBy { it.getInt("handId") }) && System.currentTimeMillis() < deadline) {
                    idle(5_000)
                    hands = doneHands(tournamentId, round, table)
                }
            }
            val newest = hands.maxOf { it.getInt("handId") }
            val target = if (item.getString("which") == "last") newest else newest - item.optInt("back", 3)
            val handId = if (item.getString("kind") != "edit") {
                target
            } else {
                hands.filter { it.getInt("handId") <= target && won(it) }.maxOfOrNull { it.getInt("handId") } ?: target
            }
            if (handId != target) log("table $round-$table: hand $target is a draw, the editor corrects hand $handId")
            val before = hands.first { it.getInt("handId") == handId }
            openTable(round, table)
            // A hand of the player saved while the editor types replaces the unsaved changes ("Table updated"), as in a
            // real venue. The editor reads the message and does it again.
            var reached = false
            fun reachedOn(after: JSONObject?): Boolean = if (item.getString("kind") == "edit") {
                // A correction is a done hand with the new score. A hand left not done would no longer count:
                // the phones would see it deleted (docs/scenarios.md).
                after != null && after.optBoolean("isDone") && after.optString("handScore") == newScoreOf(before) &&
                    after.optString("playerWinnerId") == before.optString("playerWinnerId")
            } else {
                after == null || !after.optBoolean("isDone") ||
                    after.optString("handScore") != before.optString("handScore") ||
                    after.optString("playerWinnerId") != before.optString("playerWinnerId") ||
                    // Done again by the phone with the same result: a new moment of Done.
                    after.optLong("doneAtMs", 0L).let { it != 0L && it != before.optLong("doneAtMs", 0L) }
            }
            // Six tries: on a large game day the phones save the same table often, and a save can be refused (409).
            for (attempt in 1..6) {
                // A try before can have reached the server although the editor did not see it (a message came first).
                if (attempt > 1 && reachedOn(handOf(tournamentId, round, table, handId))) {
                    reached = true
                    break
                }
                dismissTableUpdated()
                // The message can come while the editor types: the change is lost, and the editor does it again.
                val typed = runCatching { if (item.getString("kind") == "delete") deleteHand(handId, before) else editHand(handId, before) }
                if (tableUpdatedShown()) continue
                // The table can come again from the server while the editor types, without a message when the poll
                // brings the same hand (game day 3-dic): the hand shows its old score, and the editor does it again.
                if (typed.exceptionOrNull()?.message?.endsWith("before Save") == true && attempt < 6) {
                    log("table $round-$table: ${typed.exceptionOrNull()?.message}, attempt $attempt")
                    continue
                }
                typed.getOrThrow()
                // Save shows only when the table has a change. A change that did not take (a poll drew the table again)
                // leaves no Save: the editor looks at the hand and does it again.
                val hasSave = runCatching {
                    c.waitUntil(10_000) { c.onAllNodes(hasText("Save") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
                }.isSuccess
                if (!hasSave) {
                    val shown = runCatching { scoreField(handId).fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text }.getOrNull()
                    log("table $round-$table: no change to save after the ${item.getString("kind")} of hand $handId (score shown: $shown), attempt $attempt")
                    closeOpenMenu()
                    continue
                }
                // Save sends every table of the round with changes: the done hands of the other tables must stay.
                val othersBefore = doneHandsOfTheRound(tournamentId, round, except = table)
                // The message can also open just as Save is tapped: the tap goes nowhere, and the editor does it again.
                val saved = runCatching { c.clickButton("Save") }
                // The app asks before saving a hand with a result and Done off: here that is a mistake, so back.
                if (c.isOnScreen("Save without marking")) {
                    log("table $round-$table: the app asked about hands without Done, attempt $attempt")
                    c.clickLastButton("Close")
                    continue
                }
                if (tableUpdatedShown()) continue
                if (saved.isFailure) {
                    c.waitForIdle()
                    if (tableUpdatedShown()) continue
                    closeOpenMenu()
                    c.clickButton("Save")
                }
                // The table on the server has the change. A deleted hand can be written again by the player's phone
                // within seconds, with the same data (game day 3-dic): the server is read often to see the change.
                var after: JSONObject? = null
                val watchUntil = System.currentTimeMillis() + 8_000
                while (System.currentTimeMillis() < watchUntil) {
                    after = handOf(tournamentId, round, table, handId)
                    reached = reachedOn(after)
                    if (reached) break
                    idle(500)
                }
                dismissTableUpdated()
                val othersAfter = doneHandsOfTheRound(tournamentId, round, except = table)
                othersBefore.forEach { (where, hand) ->
                    val now = othersAfter[where]
                    if (now != hand) log("table $round-$table: the save of the editor changed hand $where: $hand -> ${now ?: "not done"}")
                }
                if (!reached && after != null) {
                    log("table $round-$table: after the ${item.getString("kind")} the server has hand $handId done ${after.optBoolean("isDone")}, score ${after.optString("handScore")}")
                }
                if (reached) break
                log("table $round-$table: the ${item.getString("kind")} did not reach the server, attempt $attempt")
            }
            check(reached) { "The ${item.getString("kind")} of hand $handId at table $round-$table did not reach the server" }
            log("table $round-$table: ${item.getString("kind")} of hand $handId (${item.getString("which")}, newest $newest)")
            closeTheEditor()
        }
    }

    /**
     * A table that plays on paper: its players save the seats and leave, and at the end of the round they bring the
     * sheet. The editor turns Manual scores on in the table editor, types the four totals and completes the table. The
     * totals of a table with a player of the tie are 0, so the tie stays (docs/scenarios.md).
     */
    private fun typeTheManualTotals(tournamentId: String, round: Int) {
        val cases = plan.optJSONArray("cornerCases") ?: return
        val all = (0 until cases.length()).map { cases.getJSONObject(it) }
        val item = all.firstOrNull { it.getString("kind") == "manual-totals" && it.getInt("round") == round } ?: return
        val table = item.getInt("table")
        val seatsOf = { data: JSONObject? ->
            val row = data?.optJSONObject("table")
            listOf("East", "South", "West", "North").map { row?.optString("player${it}Id").orEmpty() }
        }
        val deadline = System.currentTimeMillis() + 5 * 60_000L
        while (seatsOf(tableData(tournamentId, round, table)).any { it.isBlank() } && System.currentTimeMillis() < deadline) idle(5_000)
        val seats = seatsOf(tableData(tournamentId, round, table))
        check(seats.none { it.isBlank() }) { "Table $round-$table has no seats for the manual totals" }
        val tie = all.firstOrNull { it.getString("kind") == "tie" }
        val tied = tie?.let { seatsOf(tableData(tournamentId, it.getInt("round"), it.getInt("table"))) }.orEmpty()
        val planned = item.getJSONArray("scores").let { list -> (0 until list.length()).map { list.getString(it) } }
        val scores = if (seats.any { it in tied }) List(4) { "0" } else planned
        backToTheTournament()
        openTable(round, table)
        fun reached(): Boolean {
            val after = tableData(tournamentId, round, table)?.optJSONObject("table")
            return after?.optBoolean("useTotalsOnly") == true && after.optBoolean("isCompleted")
        }
        var saved = false
        for (attempt in 1..3) {
            // A save can take longer than the wait of the attempt before (game day 3-dic): then nothing is left to save.
            if (reached()) {
                saved = true
                break
            }
            dismissTableUpdated()
            val typed = runCatching {
                setSwitch("Manual scores", true)
                c.waitUntil(10_000) { c.onAllNodes(hasTestTag("table-total-0")).fetchSemanticsNodes().isNotEmpty() }
                scores.forEachIndexed { seat, score ->
                    c.onNode(hasTestTag("table-total-$seat")).apply { runCatching { performScrollTo() } }.performTextReplacement(score)
                }
                setSwitch("Completed", true)
                val save = hasLabel("Save") and hasClickAction() and isEnabled()
                c.waitUntil(10_000) { c.onAllNodes(save).fetchSemanticsNodes().isNotEmpty() }
                c.onAllNodes(save).onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            }
            idle(3_000)
            if (tableUpdatedShown()) continue
            typed.getOrThrow()
            saved = runCatching { c.waitUntil(30_000) { reached() } }.isSuccess
            if (saved) break
            log("table $round-$table: the manual totals did not reach the server, attempt $attempt")
        }
        check(saved) { "The manual totals of table $round-$table did not reach the server" }
        log("table $round-$table: manual totals ${scores.joinToString(" / ")}")
        closeTheEditor()
    }

    /**
     * A player of a late table did not come. Minutes after the gong the organizer substitutes the player in Players:
     * the reason is late, from this round. The highest slot of the table, so the scorer of the bots stays.
     */
    private fun substituteALatePlayer(tournamentId: String, round: Int) {
        val cases = plan.optJSONArray("cornerCases") ?: return
        val item = (0 until cases.length()).map { cases.getJSONObject(it) }
            .firstOrNull { it.getString("kind") == "substitution" && it.getInt("round") == round } ?: return
        idle(item.optLong("afterMinutes", 1) * 60_000)
        val table = item.getInt("table")
        val list = E2eApi.call("GET", "/public/tournaments/$tournamentId/tables?roundId=$round").json().getJSONArray("tables")
        val ids = (0 until list.length()).map { list.getJSONObject(it) }.firstOrNull { it.getInt("tableId") == table }?.optJSONArray("playerIds")
        checkNotNull(ids) { "Table $round-$table has no players" }
        val slotId = (0 until ids.length()).maxOf { ids.getInt(it) }
        val slot = slots.first { it.slot == slotId }
        // The menu of a player has Substitute once a table of the tournament has a hand, and the Players screen reads
        // the tables when it opens: it is opened once the first hand of the round is saved, as an organizer sees it.
        val tableIds = (0 until list.length()).map { list.getJSONObject(it).getInt("tableId") }
        val deadline = System.currentTimeMillis() + 600_000
        while (tableIds.none { doneHands(tournamentId, round, it).isNotEmpty() }) {
            if (System.currentTimeMillis() > deadline) {
                log("round $round has no hand after 10 minutes")
                break
            }
            idle(15_000)
        }
        c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players", timeoutMs = 60_000)
        fourPeopleLeave(tournamentId, round, list)
        // The search finds the slot by its EMA number. The email of the slot is the other key that only it has: it is
        // tried when the EMA number shows no single row.
        val oneRow = { c.onAllNodes(hasContentDescription("Player actions") and hasClickAction()).fetchSemanticsNodes().size == 1 }
        val rowsBefore = c.onAllNodes(hasContentDescription("Player actions") and hasClickAction()).fetchSemanticsNodes().size
        val unassignedBefore = c.onAllNodes(hasText("Not assigned")).fetchSemanticsNodes().size
        log("players screen: $rowsBefore rows shown, $unassignedBefore of them not assigned")
        c.onAllNodes(hasSetTextAction() and hasText("Search")).onLast().performTextInput(slot.emaId)
        // The EMA registry and the tables load after the slots: the row of the player can take a while to show.
        if (!runCatching { c.waitUntil(90_000) { oneRow() } }.isSuccess) {
            val rows = c.onAllNodes(hasContentDescription("Player actions") and hasClickAction()).fetchSemanticsNodes().size
            log("the search of EMA ${slot.emaId} (slot $slotId) shows $rows rows, so the test searches the email")
            c.onAllNodes(hasSetTextAction()).onLast().performTextClearance()
            c.onAllNodes(hasSetTextAction()).onLast().performTextInput(slot.email)
            c.waitUntil(20_000) { oneRow() }
        }
        // The list filters while the search is typed: a tap on the row being replaced is lost, so the menu is opened again.
        // The menu has Substitute once the tables of the tournament show progress: until then it is closed and opened again.
        for (attempt in 1..8) {
            if (c.isOnScreen("Substitute")) break
            c.waitForIdle()
            c.onAllNodes(hasContentDescription("Player actions") and hasClickAction()).onFirst().tap()
            if (runCatching { c.waitForText("Substitute", timeoutMs = 10_000) }.isSuccess) break
            log("the menu of slot $slotId has no Substitute yet, attempt $attempt")
            closeOpenMenu()
            idle(10_000)
        }
        c.waitForText("Substitute")
        c.clickLastButton("Substitute")
        c.waitForText("First round of the substitute")
        c.onAllNodes(hasText("The player came late.")).onLast().tap()
        c.onAllNodes(hasText("$round") and hasClickAction()).onLast().tap()
        c.clickLastButton("Substitute")
        c.waitForNoText("First round of the substitute", timeoutMs = 60_000)
        val saved = E2eApi.call("GET", "/public/tournaments/$tournamentId/players").json().getJSONArray("players")
        val substitution = (0 until saved.length()).map { saved.getJSONObject(it) }.first { it.getInt("id") == slotId }.optJSONObject("substitution")
        check(substitution?.optString("reason") == item.getString("reason") && substitution.optInt("fromRound") == round) {
            "The substitution of slot $slotId is not on the server: $substitution"
        }
        log("slot $slotId of table $round-$table substituted (late, from round $round)")
        // The keyboard of the search is still open: the first back key only closes it.
        backToTheTournament()
    }

    private var adminToken: String? = null
    private var adminTokenAt = 0L

    /** The organizer's own session for the API, renewed every 30 minutes (a token lasts an hour). */
    private fun adminToken(): String? {
        if (adminToken == null || System.currentTimeMillis() - adminTokenAt > 30 * 60_000L) {
            val body = JSONObject().put("email", email).put("password", password).toString()
            val reply = runCatching { E2eApi.call("POST", "/auth/signIn", body = body) }.getOrNull()
            adminToken = reply?.takeIf { it.status == 200 }?.json()?.optString("idToken")?.takeIf { it.isNotBlank() }
            adminTokenAt = System.currentTimeMillis()
        }
        return adminToken
    }

    /**
     * The table as the organizer sees it. The public route hides the hands and the manual totals of the hidden rounds
     * (every new tournament hides its last one) and is cached, so the organizer reads the admin route (game day 3-dic).
     */
    private fun tableData(tournamentId: String, round: Int, table: Int): JSONObject? {
        val token = adminToken()
        if (token != null) {
            val reply = runCatching { E2eApi.call("GET", "/tournaments/$tournamentId/tables/$round/$table", token = token) }.getOrNull()
            if (reply?.status == 200) return reply.json()
            if (reply?.status == 401) adminToken = null
        }
        val reply = runCatching { E2eApi.call("GET", "/public/tournaments/$tournamentId/tables/$round/$table") }.getOrNull()
        return if (reply?.status == 200) reply.json() else null
    }

    private fun doneHands(tournamentId: String, round: Int, table: Int): List<JSONObject> {
        val hands = tableData(tournamentId, round, table)?.optJSONArray("hands") ?: return emptyList()
        return (0 until hands.length()).map { hands.getJSONObject(it) }.filter { it.optBoolean("isDone") }
    }

    /** The done hands of the other tables of the round, "table#hand" to "winner/score". A player only adds hands. */
    private fun doneHandsOfTheRound(tournamentId: String, round: Int, except: Int): Map<String, String> {
        val reply = runCatching { E2eApi.call("GET", "/public/tournaments/$tournamentId/rounds/$round/tables-with-hands") }.getOrNull()
        if (reply?.status != 200) return emptyMap()
        val tables = reply.json().getJSONArray("tables")
        return buildMap {
            for (index in 0 until tables.length()) {
                val item = tables.getJSONObject(index)
                val tableId = item.getJSONObject("table").optInt("tableId")
                if (tableId == except) continue
                val hands = item.optJSONArray("hands") ?: continue
                for (h in 0 until hands.length()) {
                    val hand = hands.getJSONObject(h)
                    if (!hand.optBoolean("isDone")) continue
                    put("$tableId#${hand.optInt("handId")}", "${hand.optString("playerWinnerId")}/${hand.optString("handScore")}")
                }
            }
        }
    }

    private fun handOf(tournamentId: String, round: Int, table: Int, handId: Int): JSONObject? {
        val hands = tableData(tournamentId, round, table)?.optJSONArray("hands") ?: return null
        return (0 until hands.length()).map { hands.getJSONObject(it) }.firstOrNull { it.getInt("handId") == handId }
    }

    /** The table editor of the tournament screen: the tab of the round, then the chip of the table. */
    private fun openTable(round: Int, table: Int) {
        // Each round has its tab under the top bar.
        // The message of a table changed by a player covers the screen: the editor closes it first, also when it comes
        // while the chip is pressed (game day 2-dic).
        dismissTableUpdated()
        c.goToRound(round)
        var selected: Result<Unit> = Result.failure(IllegalStateException("not selected"))
        for (attempt in 1..3) {
            selected = runCatching { c.selectTable(table) }
            if (selected.isSuccess) break
            dismissTableUpdated()
        }
        selected.getOrThrow()
        c.waitForText("hands done.", substring = true, timeoutMs = 60_000)
    }

    private fun cell(handId: Int, field: String) = c.onNode(hasTestTag("hand-$handId-$field"), useUnmergedTree = true)

    private fun tapCell(handId: Int, field: String) {
        // A touch can fail to go in while the screen recomposes (game day 2-dic): the editor waits and taps again, and
        // the last time uses the click action of the button.
        for (attempt in 1..3) {
            // The hands are far down the screen, under Round control and the table (game day 2-dic): every list
            // scrolls to the hand before the tap, which would land outside the screen otherwise.
            c.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().indices.forEach { index ->
                runCatching { c.onAllNodes(hasScrollToNodeAction())[index].performScrollToNode(hasTestTag("hand-$handId-$field")) }
            }
            c.waitForIdle()
            // By its click action when it has one: a cell at the bottom edge sits under the floating "Results r… ·
            // checked" label, and a touch there copies the revision instead (game day 2-dic).
            val tag = hasTestTag("hand-$handId-$field")
            val clickable = c.onAllNodes(hasClickAction() and (tag or hasAnyAncestor(tag)), useUnmergedTree = true)
            if (clickable.fetchSemanticsNodes().isNotEmpty()) {
                clickable.onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                break
            }
            val tapped = runCatching {
                cell(handId, field).apply { runCatching { performScrollTo() } }.performTouchInput { click(center) }
            }
            if (tapped.isSuccess) break
            if (tapped.exceptionOrNull()?.message?.contains("Failed to inject touch input") != true) tapped.getOrThrow()
            c.waitForIdle()
            Thread.sleep(500)
            if (attempt == 3) cell(handId, field).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        }
        c.waitForIdle()
    }

    private fun scoreField(handId: Int) =
        c.onAllNodes(hasSetTextAction() and hasAnyAncestor(hasTestTag("hand-$handId-score")), useUnmergedTree = true).onFirst()

    /** A second tap on the chosen seat button clears it. The buttons carry the id of their player. */
    private fun clearPlayer(handId: Int, field: String, playerId: String) {
        if (playerId.isBlank() || playerId == "-") return
        tapCell(handId, "$field-$playerId")
        c.waitForIdle()
    }

    /** A closed hand shows only its summary: its arrow opens it. */
    private fun openHand(handId: Int) {
        val opened = { c.onAllNodes(hasTestTag("hand-$handId-score"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        // A tap while the table is drawn again after a poll does nothing (game day 2-dic): the editor taps again.
        repeat(3) {
            if (opened()) return
            tapCell(handId, "toggle")
            runCatching { c.waitUntil(8_000) { opened() } }
        }
        check(opened()) { "Hand $handId does not open" }
    }

    /**
     * A menu of a player cell that stays open takes the touches of the screen: no tap reaches the editor. The menu is a
     * window of its own, so there is more than one root, and the back key closes it without leaving the editor.
     */
    private fun closeOpenMenu() {
        repeat(3) {
            if (c.onAllNodes(isRoot()).fetchSemanticsNodes().size <= 1 || tableUpdatedShown()) return
            shell("input keyevent KEYCODE_BACK")
            idle(1_000)
        }
    }

    /**
     * A done hand is locked: Done off opens its fields. A tap can land while the table is drawn again after a poll and
     * do nothing, so the editor looks at the score field and taps again.
     */
    private fun unlockHand(handId: Int) {
        val open = hasSetTextAction() and hasAnyAncestor(hasTestTag("hand-$handId-score")) and isEnabled()
        repeat(3) {
            openHand(handId)
            if (c.onAllNodes(open, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) return
            setDone(handId, false)
            runCatching { c.waitUntil(5_000) { c.onAllNodes(open, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() } }
        }
        check(c.onAllNodes(open, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) { "Hand $handId stays locked after Done off" }
    }

    /**
     * Opens the hand and writes its score. The poll of the table can draw it again between the look and the typing: the
     * field is then a new node, so the editor looks for it and types again.
     */
    private fun writeScore(handId: Int, score: String) {
        for (attempt in 1..5) {
            unlockHand(handId)
            val typed = runCatching { scoreField(handId).performTextReplacement(score) }
            if (typed.isSuccess) return
            log("the score of hand $handId was drawn again while typing, attempt $attempt")
            c.waitForIdle()
        }
        unlockHand(handId)
        scoreField(handId).performTextReplacement(score)
    }

    /** The hand no longer counts: Done off, no winner, no loser, no score. */
    private fun deleteHand(handId: Int, before: JSONObject) {
        writeScore(handId, "")
        clearPlayer(handId, "winner", before.optString("playerWinnerId"))
        clearPlayer(handId, "loser", before.optString("playerLooserId"))
    }

    /** Another score that is valid for any hand, also a chicken hand (8 to 16). */
    private fun newScoreOf(before: JSONObject) = if (before.optString("handScore") == "11") "10" else "11"

    private fun editHand(handId: Int, before: JSONObject) {
        val score = newScoreOf(before)
        writeScore(handId, score)
        setDone(handId, true)
        // Ticking Done closes the hand: it is opened again to read its score.
        openHand(handId)
        // What Save sends: the new score in a hand that is done. Anything else is typed again.
        // A done hand is locked: its field has no text action, so the score is read from the cell.
        val shown = c.onAllNodes(hasAnyAncestor(hasTestTag("hand-$handId-score")), useUnmergedTree = true).fetchSemanticsNodes()
            .firstNotNullOfOrNull { it.config.getOrNull(SemanticsProperties.EditableText)?.text }
        check(shown == score && isDone(handId) == true) { "Hand $handId shows score $shown and done ${isDone(handId)} before Save" }
    }

    /** The Done box of a hand, by its toggle state: a touch at the centre of its cell can land on the sticky header. */
    private fun doneBox(handId: Int) =
        c.onAllNodes(isToggleable() and hasAnyAncestor(hasTestTag("hand-$handId-done")), useUnmergedTree = true)

    private fun isDone(handId: Int): Boolean? = doneBox(handId).fetchSemanticsNodes().firstOrNull()
        ?.config?.getOrNull(SemanticsProperties.ToggleableState)?.let { it == androidx.compose.ui.state.ToggleableState.On }

    /** Turns Done of a hand on or off. The app refuses Done for a hand that is not valid: the error says so. */
    private fun setDone(handId: Int, on: Boolean) {
        runCatching { cell(handId, "done").performScrollTo() }
        repeat(3) {
            if (isDone(handId) == on) return
            runCatching { doneBox(handId).onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) }
            runCatching { c.waitUntil(5_000) { isDone(handId) == on } }
        }
        check(isDone(handId) == on) { "Done of hand $handId stays ${isDone(handId)}, the editor wanted $on" }
    }

    /** A save of a player while the editor works shows "Table updated", or "Tables updated" when other tables changed too. */
    private fun tableUpdatedShown(): Boolean = c.isOnScreen("Table updated") || c.isOnScreen("Tables updated")

    private fun dismissTableUpdated() {
        repeat(3) {
            if (!tableUpdatedShown()) return
            c.clickLastButton("Close")
            c.waitUntil(10_000) { !tableUpdatedShown() }
        }
    }

    private fun closeTheEditor() {
        dismissTableUpdated()
        c.waitForTournamentScreen(timeoutMs = 60_000)
    }

    private fun tournamentIdOf(name: String): String {
        val list = E2eApi.call("GET", "/public/tournaments").json().getJSONArray("tournaments")
        return (0 until list.length()).map { list.getJSONObject(it) }.first { it.getString("name") == name }.getString("id")
    }

    private fun openTables(tournamentId: String, round: Int): Int {
        val reply = runCatching { E2eApi.call("GET", "/public/tournaments/$tournamentId/rounds/$round/tables-with-hands") }.getOrNull()
        if (reply == null || reply.status != 200) return Int.MAX_VALUE
        val tables = reply.json().getJSONArray("tables")
        return (0 until tables.length()).count { !tables.getJSONObject(it).getJSONObject("table").optBoolean("isCompleted") }
    }

    /** Lets the app run in real time while the organizer waits. */
    private fun idle(ms: Long) {
        val until = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < until) {
            runCatching {
                c.mainClock.advanceTimeBy(500)
                c.waitForIdle()
            }
            Thread.sleep(500)
        }
    }

    /**
     * A button of the Timer by its click action. A tap is injected into the window with the focus, and on the emulator
     * the focus can stay on another window (the launcher) while the Timer shows: the taps are then refused.
     */
    private fun timerAction(text: String) {
        c.waitUntil(10_000) { c.onAllNodes(hasLabel(text) and hasClickAction() and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(hasLabel(text) and hasClickAction() and isEnabled()).onFirst()
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        c.waitForIdle()
    }

    /** Play on the Timer of the tournament, as in TournamentJourneyTest. The Timer opens in its own window. */
    private fun startRoundOnTheTimer(tournamentId: String, round: Int) {
        c.clickButton("Timer")
        // A round stopped in Round control opens as "Time is up.", with no Start or Pause: only the round arrows.
        c.waitForAnyText("Start timer", "Pause timer", "Increase round", timeoutMs = 60_000)
        // The Timer loads its round after it opens: the organizer lets it settle before choosing the round.
        idle(3_000)
        val deadline = System.currentTimeMillis() + 180_000
        while (true) {
            c.settle()
            if (c.isOnScreen("Round $round") && c.isOnScreen("Start timer")) break
            check(System.currentTimeMillis() < deadline) { "The Timer did not reach round $round" }
            // A tap while the new Timer window takes the focus is refused ("Failed to inject touch input"): the loop
            // looks again and taps again until its deadline.
            val tapped = runCatching {
                when {
                    // The round before still has open tables: the Timer shows no gong until they are closed, with its
                    // Close them (Ernesto, 2026-12-15).
                    c.isOnScreen("Round $round") && c.isOnScreen("Close them") -> {
                        log("round $round: the Timer shows the open tables of round ${round - 1}, the organizer closes them")
                        timerAction("Close them")
                        c.waitForText("Start timer", timeoutMs = 60_000)
                        check(openTables(tournamentId, round - 1) == 0) { "Round ${round - 1} still has open tables after Close them" }
                    }
                    c.isOnScreen("Pause timer") -> {
                        timerAction("Pause timer")
                        c.waitForText("Start timer", timeoutMs = 10_000)
                    }
                    // Past the round (the Timer moved on while it loaded, game day 3-dic): back one round.
                    (round + 1..round + 3).any { c.isOnScreen("Round $it") } -> timerAction("Decrease round")
                    c.isOnScreen("Increase round") -> timerAction("Increase round")
                }
            }
            if (tapped.isFailure) {
                log("a tap on the Timer was refused (${tapped.exceptionOrNull()?.message?.take(80)}), it is tried again")
                Thread.sleep(1_000)
            }
        }
        for (attempt in 1..5) {
            if (runCatching { timerAction("Start timer") }.isSuccess) break
            log("the tap on Start timer was refused, attempt $attempt")
            Thread.sleep(1_000)
        }
        // One round at a time: should the server still find open tables in the round before, it asks first, and the
        // organizer closes them and starts.
        c.waitForAnyText("Pause timer", "Close them and start", timeoutMs = 60_000)
        if (c.isOnScreen("Close them and start")) {
            log("round $round: the Play asks to close the open tables of round ${round - 1} first, the organizer closes them")
            timerAction("Close them and start")
            c.waitForText("Pause timer", timeoutMs = 60_000)
            check(openTables(tournamentId, round - 1) == 0) { "Round ${round - 1} still has open tables after the dialog" }
        }
        c.waitForText("Pause timer")
        val clocks = E2eApi.call("GET", "/public/tournaments/$tournamentId/round-clocks").json().getJSONArray("roundClocks")
        check((0 until clocks.length()).any { clocks.getJSONObject(it).getInt("roundId") == round }) { "Round $round has no clock" }
        // The organizer closes the Timer window. Its back key is not reliable on the emulator: it can leave the Timer
        // alive behind the app, where its texts still show to the test.
        closeTheTimerWindow()
        backToTheTournament()
    }

    /**
     * Back to the tournament screen. A back key can be used up by a keyboard or lost while a window takes the focus, and
     * a tap meanwhile is not injected: each try is a back key, then the Back of the top bar when there is one.
     */
    private fun backToTheTournament() {
        repeat(4) {
            if (c.isTournamentScreen() && mainActivityResumed()) return
            // The tree of a window in the background is still readable, but its back keys go to the window in front.
            bringTheAppToTheFront()
            if (c.isTournamentScreen()) return
            val focus = shell("dumpsys window").lines().firstOrNull { line -> "mCurrentFocus" in line }?.trim()?.take(120)
            log("back to the tournament, attempt ${it + 1}: resumed ${resumedActivities()}, ${timerActivities().size} timers, focus $focus")
            shell("input keyevent KEYCODE_BACK")
            runCatching { c.waitForTournamentScreen(timeoutMs = 5_000) }
            if (c.isTournamentScreen()) return
            // The Timer window has no Back of its own: the Back under it would leave the tournament.
            // When its back key is lost, the test closes the Timer as its back key would.
            if (timerActivities().isNotEmpty()) {
                closeTheTimerWindow()
            } else {
                // The Back of the top bar by its click action: a tap is injected into the window with the focus,
                // which is not always the app after the Timer window closes.
                // On a tablet the Back shows its label, so it is found by its text or its description. It is off while
                // the screen loads.
                val clicked = runCatching {
                    c.waitUntil(15_000) { c.onAllNodes(hasLabel("Back") and hasClickAction() and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
                    c.onAllNodes(hasLabel("Back") and hasClickAction() and isEnabled()).onFirst()
                        .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                }
                if (clicked.isFailure) log("the Back of the top bar did not answer: ${clicked.exceptionOrNull()?.message?.take(80)}")
            }
            runCatching { c.waitForTournamentScreen(timeoutMs = 15_000) }
        }
        c.waitForTournamentScreen(timeoutMs = 60_000)
    }

    private fun resumedActivities(): List<String> {
        var names = emptyList<String>()
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync {
            names = androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(androidx.test.runner.lifecycle.Stage.RESUMED)
                .map { it.javaClass.simpleName }
        }
        return names
    }

    private fun mainActivityResumed() = "MainActivity" in resumedActivities()

    /**
     * The Timer and the rankings open in tasks of their own. When one of them closes, the task of the app is not
     * always the one in front. FLAG_ACTIVITY_REORDER_TO_FRONT (with NEW_TASK, 0x10020000) brings the running
     * MainActivity back as it is. A launcher intent would not: the test started the app with another intent, so the
     * launcher intent makes a second MainActivity, with its own graph of the admin part.
     */
    private fun bringTheAppToTheFront() {
        if (mainActivityResumed()) return
        val packageName = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext.packageName
        log("the app is not in front (resumed: ${resumedActivities()}), so the test brings it back")
        shell("am start -f 0x10020000 -n $packageName/com.etologic.mahjongtournamentsuite.MainActivity")
        val until = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < until && !mainActivityResumed()) Thread.sleep(500)
        runCatching { c.waitForIdle() }
    }

    /** The Timer activities that are alive, in front or behind the app. */
    private fun timerActivities(): List<android.app.Activity> {
        var found = emptyList<android.app.Activity>()
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val monitor = androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry.getInstance()
            found = listOf(
                androidx.test.runner.lifecycle.Stage.RESUMED,
                androidx.test.runner.lifecycle.Stage.PAUSED,
                androidx.test.runner.lifecycle.Stage.STOPPED,
            ).flatMap { monitor.getActivitiesInStage(it) }.filter { it.javaClass.simpleName == "TimerActivity" }
        }
        return found
    }

    /** Finishes the Timer activity, which is what its back key does. */
    private fun closeTheTimerWindow() {
        val timers = timerActivities()
        if (timers.isEmpty()) return
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync { timers.forEach { it.finish() } }
        val until = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < until && timerActivities().isNotEmpty()) Thread.sleep(500)
        log("the test closed the Timer window (${timers.size})")
        Thread.sleep(1_000)
        bringTheAppToTheFront()
    }

    /**
     * Round control warns of open tables in ended rounds. Review goes to the first round with open tables, where the box
     * "Select open tables (N)" checks them all and "Close selected (N)" closes them (Ernesto, 2026-11-29), until the
     * server has no open table in the ended rounds.
     */
    private fun closeOpenTablesOfEndedRounds(tournamentId: String, lastEndedRound: Int) {
        fun open() = (1..lastEndedRound).sumOf { openTables(tournamentId, it).coerceAtMost(1_000) }
        if (open() == 0) return
        c.openRoundControl()
        idle(5_000)
        val deadline = System.currentTimeMillis() + 300_000
        while (open() > 0 && System.currentTimeMillis() < deadline) {
            runCatching { dismissTableUpdated() }
            val review = hasText("Review") and hasClickAction() and isEnabled()
            if (c.onAllNodes(review).fetchSemanticsNodes().isNotEmpty()) {
                runCatching { c.onAllNodes(review).onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) }
                idle(3_000)
            }
            clickTagged("tables_complete_selected", onlyEnabled = true) || clickTagged("tables_select_open", onlyEnabled = true)
            idle(5_000)
        }
        check(open() == 0) { "${open()} tables still open in rounds 1..$lastEndedRound after the review" }
        log("the organizer closed the open tables of the ended rounds")
        // After the Timer window closes the focus can stay on the launcher, which takes a back key of the shell.
        backToTheTournament()
    }

    /** Scrolls every list to the node with [tag] and presses it by its click action. */
    private fun clickTagged(tag: String, onlyEnabled: Boolean): Boolean {
        val tagged = hasTestTag(tag)
        c.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().indices.forEach { index ->
            runCatching { c.onAllNodes(hasScrollToNodeAction())[index].performScrollToNode(tagged) }
        }
        c.waitForIdle()
        var matcher = hasClickAction() and (tagged or hasAnyAncestor(tagged))
        if (onlyEnabled) matcher = matcher and isEnabled()
        val nodes = c.onAllNodes(matcher, useUnmergedTree = true)
        if (nodes.fetchSemanticsNodes().isEmpty()) return false
        return runCatching { nodes.onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) }.isSuccess
    }

    private companion object {
        const val TAG = "SCENARIO"
        const val ORGANIZATION = "Game day club"
        const val CO_ORGANIZATION = "Game day co-club"
        const val CLUB_ADMIN = "Bot club admin"
    }
}
