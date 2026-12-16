package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.etologic.mahjongtournamentsuite.MainActivity
import com.etologic.mahjongtournamentsuite.data.network.BackendUrlOverride
import android.os.ParcelFileDescriptor
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isRoot
import com.etologic.mahjongtournamentsuite.e2e.E2E_BACKEND_URL
import com.etologic.mahjongtournamentsuite.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.e2e.E2eApi
import com.etologic.mahjongtournamentsuite.e2e.FreshAppState
import com.etologic.mahjongtournamentsuite.e2e.WAIT_MS
import com.etologic.mahjongtournamentsuite.e2e.field
import com.etologic.mahjongtournamentsuite.e2e.hasLabel
import com.etologic.mahjongtournamentsuite.e2e.scrollToIfHidden
import com.etologic.mahjongtournamentsuite.e2e.shell
import com.etologic.mahjongtournamentsuite.e2e.tap
import com.etologic.mahjongtournamentsuite.e2e.text
import com.etologic.mahjongtournamentsuite.e2e.waitForText
import com.etologic.mahjongtournamentsuite.e2e.windowOf
import com.etologic.mahjongtournamentsuite.player.PLAYER_CHOICE_TAG
import org.junit.rules.ExternalResource
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runners.model.Statement
import androidx.compose.ui.semantics.SemanticsNode
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import java.io.File

/** A test rule that clears the state, then lets the test start the activity itself. */
class PlayerAppRule {
    val compose: ComposeTestRule = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null

    // The activity is not closed when a test ends. The test orchestrator ends the process. Closing the activity while a
    // screen is open can crash the navigation library in the test harness. A test can still call [close] to restart.
    val chain: TestRule = RuleChain.outerRule(FreshAppState()).around(compose).around(FailureReport(compose))

    fun launch() {
        BackendUrlOverride.functionsBaseUrl = E2E_BACKEND_URL
        launchKeepingBackend()
    }

    /** Saves a session for the account, so the app starts already signed in. */
    fun signInThroughFile(email: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.filesDir, "auth_session.json").writeText(E2eApi.sessionFileText(email))
    }

    /** Starts the app with the backend address that the test has set. */
    fun launchKeepingBackend() {
        // A build with Firebase settings asks for the analytics consent. The test accepts it before the start.
        InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences("mts_telemetry", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("consent", true).commit()
        scenario = ActivityScenario.launch(MainActivity::class.java)
        // The first frame can come a little later than the launch. Wait until the app has a Compose screen.
        repeat(50) {
            if (runCatching { compose.waitForIdle() }.isSuccess) return
            Thread.sleep(200)
        }
    }

    fun close() {
        // Let a running screen change end. Closing during it can crash the navigation library.
        runCatching {
            compose.mainClock.advanceTimeBy(2_000)
            compose.waitForIdle()
        }
        scenario?.close()
        scenario = null
    }
}

/**
 * Opens the sign-in form. Everything is public, so the app opens on the tournament list and the Sign in button of the
 * top bar opens the form.
 */
fun ComposeTestRule.openSignIn() {
    val emailField = hasSetTextAction() and hasText("Email")
    waitForText("Sign in")
    if (onAllNodes(emailField).fetchSemanticsNodes().isEmpty()) clickButton("Sign in")
    waitUntil(WAIT_MS) { onAllNodes(emailField).fetchSemanticsNodes().isNotEmpty() }
}

/** Types into the sign-in form and presses the button. */
fun ComposeTestRule.signIn(email: String, password: String = E2eAccounts.PASSWORD) {
    openSignIn()
    onNodeWithText("Email").performTextInput(email)
    onNodeWithText("Password").performTextInput(password)
    clickButton("Sign in")
}

/**
 * Opens the own page from Me: the button "See all your stats" is under the place in Me, where the floating "Go to my
 * table" can cover it, so it gets its click action instead of a touch.
 */
fun ComposeTestRule.openOwnPage() {
    waitUntil(WAIT_MS) { onAllNodes(hasTestTag("me-player")).fetchSemanticsNodes().isNotEmpty() }
    onNode(hasTestTag("me-player")).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
}

/**
 * Opens the table with [text] (such as "Table 6") from the card "Tables" of a player page. The card shows one round at a
 * time behind its round tabs (2026-12-15), so each round is tried until the table shows. The floating buttons can sit
 * over the card: the table gets its click action, not a touch.
 */
fun ComposeTestRule.openTableOfTablesCard(text: String) {
    val card = androidx.compose.ui.test.hasTestTag("tables-card")
    waitUntil(WAIT_MS) { onAllNodes(card).fetchSemanticsNodes().isNotEmpty() }
    onNode(card).performScrollTo()
    val table = hasText(text, substring = true) and hasClickAction() and hasAnyAncestor(card)
    val roundTab = SemanticsMatcher("round tab") {
        it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag)?.startsWith("round_tab_") == true
    } and hasAnyAncestor(card)
    if (onAllNodes(table).fetchSemanticsNodes().isEmpty()) {
        val tabs = onAllNodes(roundTab).fetchSemanticsNodes().size
        for (index in 0 until tabs) {
            onAllNodes(roundTab)[index].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            waitForIdle()
            if (onAllNodes(table).fetchSemanticsNodes().isNotEmpty()) break
        }
    }
    onAllNodes(table)[0].performScrollTo().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
}

fun ComposeTestRule.clickButton(text: String) {
    if (!text.equals(TABLE_REMINDER_GO, ignoreCase = true) && !text.equals(TABLE_REMINDER_LATER, ignoreCase = true)) closeTableReminder()
    // On a phone the keyboard can cover the button.
    runCatching { androidx.test.espresso.Espresso.closeSoftKeyboard() }
    val label = hasLabel(text)
    // The screens turn their buttons off while they load. A tap on a button that is off does nothing.
    if (onAllNodes(label and hasClickAction()).fetchSemanticsNodes().isNotEmpty()) {
        waitUntil(WAIT_MS) { onAllNodes(label and hasClickAction() and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
    }
    val enabled = onAllNodes(label and hasClickAction() and isEnabled())
    val merged = if (enabled.fetchSemanticsNodes().isNotEmpty()) enabled else onAllNodes(label and hasClickAction())
    val nodes = merged.fetchSemanticsNodes()
    // A dialog is a window of its own over the screen, and its tree comes after the screen's: its button is the one to
    // press, also when the screen under it has one with the same text (the Back of a form that opens as a dialog).
    val topWindow = nodes.lastOrNull()?.let(::windowOf)
    val button = if (nodes.isNotEmpty()) merged[nodes.indexOfFirst { windowOf(it) == topWindow }] else onAllNodes(label, useUnmergedTree = true)[0]
    // A button outside a scroll container is already visible.
    button.scrollToIfHidden()
    // There a touch can still reach the screen under the dialog, so the button of the dialog gets its click action.
    if (nodes.map(::windowOf).distinct().size > 1) button.performSemanticsAction(SemanticsActions.OnClick) else button.tap()
}

/**
 * When a test fails, this rule adds the texts on the screen to the error message and saves a screenshot with the shell.
 * Read the screenshots with: adb pull /sdcard/Download/e2e
 */
class FailureReport(private val compose: ComposeTestRule) : TestWatcher() {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            try {
                base.evaluate()
            } catch (skipped: org.junit.AssumptionViolatedException) {
                // A test that does not apply to this run (assumeTrue) is skipped, not failed.
                throw skipped
            } catch (error: Throwable) {
                val name = "${description.className.substringAfterLast('.')}.${description.methodName}"
                runCatching {
                    shell("mkdir -p /sdcard/Download/e2e")
                    shell("screencap -p /sdcard/Download/e2e/$name.png")
                }
                val screen = runCatching {
                    compose.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().joinToString("\n") { it.toDebugString() }
                }.getOrElse { "(no screen: ${it.message})" }
                throw AssertionError("${error.message}\n--- screen ---\n$screen", error)
            }
        }
    }
}

/**
 * Opens a tournament of the list with a tap on its card, and then its [tab] when one is given ("Tables", "Ranking").
 * A tournament opens on Me while the signed-in player plays it, or on Info (2026-12-09).
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.openTournament(name: String, tab: String? = null) {
    scrollListTo(name)
    val card = hasText(name) and hasClickAction()
    waitUntil(WAIT_MS) { onAllNodes(card).fetchSemanticsNodes().isNotEmpty() }
    runCatching { onAllNodes(card)[0].performScrollTo() }
    onAllNodes(card)[0].performClick()
    if (tab != null) {
        waitUntil(WAIT_MS) { onAllNodes(hasText(tab) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText(tab) and hasClickAction())[0].performClick()
    }
}

/** Presses the chip of a table in the row of table chips. */
fun ComposeTestRule.selectTable(number: Int) {
    onAllNodes(hasClickAction() and hasAnyDescendant(hasText(number.toString())), useUnmergedTree = true)[0].performClick()
}

@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.assertNoText(text: String, substring: Boolean = false) {
    onAllNodes(hasText(text, substring = substring) or hasContentDescription(text, substring = substring)).assertCountEquals(0)
}

/** Base class of the player app tests. */
abstract class PlayerE2eTest {
    protected val app = PlayerAppRule()

    @get:org.junit.Rule
    val rules: TestRule = app.chain

    protected val c get() = app.compose

    /** Runs a test. On Android the rules of the class give each test a clean app; the shared tests call it as on iOS. */
    protected fun e2e(block: () -> Unit) = block()

    /**
     * Runs a test with the largest text of the system (200 %), set in the settings of the emulator before the app starts
     * and put back afterwards.
     */
    protected fun e2eLargeText(block: () -> Unit) {
        setSystemFontScale(LARGE_TEXT_E2E_SCALE)
        try {
            block()
        } finally {
            setSystemFontScale(1f)
        }
    }

    /** Starts the app with a saved session of the account. [ready] is a text that shows when the first screen has loaded. */
    protected fun start(email: String, ready: String = "Test - Live ongoing tournament") {
        app.signInThroughFile(email)
        app.launch()
        c.waitForText(ready)
    }
}

fun SemanticsNodeInteraction.performTextInputText(text: String) = performTextInput(text)

/** Scrolls the lazy list of the screen until a text is composed. */
@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.scrollListTo(text: String, substring: Boolean = false) {
    val matcher = hasText(text, substring = substring)
    waitUntil(WAIT_MS) {
        if (onAllNodes(matcher).fetchSemanticsNodes().isEmpty()) {
            onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().indices.forEach { index ->
                runCatching { onAllNodes(hasScrollToNodeAction())[index].performScrollToNode(matcher) }
            }
        }
        onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
    }
}

/**
 * Chooses the player at [index] in a step of a hand dialog: the winner or who discarded. The dialogs show no winds,
 * so the players are found by their tag, in the order of the dialog.
 */
fun ComposeTestRule.pickPlayer(index: Int) {
    // With a big text the choices are taller than the dialog: the choice is scrolled into view first, or the tap lands
    // outside the dialog and closes it.
    onAllNodesWithTag(PLAYER_CHOICE_TAG)[index].apply { scrollToIfHidden() }.performClick()
}

/**
 * Types the score of a hand. The phone and tablet apps type it on the numpad of the dialog (the field is read only);
 * without the numpad, in the field.
 */
fun ComposeTestRule.typeHandScore(score: String) {
    val numpad = hasTestTag(com.etologic.mahjongtournamentsuite.player.SCORE_NUMPAD_TAG)
    if (onAllNodes(numpad).fetchSemanticsNodes().isEmpty()) {
        field("Hand score").performTextInput(score)
        return
    }
    score.forEach { key ->
        onAllNodes(hasText(key.toString()) and hasClickAction() and hasAnyAncestor(numpad))[0].apply { scrollToIfHidden() }.performClick()
        waitForIdle()
    }
}

/** Closes the "Go to my table" notice of a player whose round plays, with its Later button, when it shows. */
fun ComposeTestRule.closeTableReminder() {
    // The floating button that stays while the round plays says "Go to my table" too, but has no Later next to it.
    val later = hasText(TABLE_REMINDER_LATER, ignoreCase = true) and hasClickAction()
    val reminder = later and androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasAnyDescendant(hasText(TABLE_REMINDER_GO, ignoreCase = true) and hasClickAction()))
    if (onAllNodes(reminder).fetchSemanticsNodes().isEmpty()) return
    onAllNodes(reminder).onLast().tap()
    runCatching { waitUntil(WAIT_MS) { onAllNodes(reminder).fetchSemanticsNodes().isEmpty() } }
}

private const val TABLE_REMINDER_GO = "Go to my table"
private const val TABLE_REMINDER_LATER = "Later"

/** The largest text of the system that the tests use: 200 %, the largest of Android. */
const val LARGE_TEXT_E2E_SCALE = 2f

/** Sets the size of the text of the system, as the accessibility settings do. */
private fun setSystemFontScale(scale: Float) {
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    automation.executeShellCommand("settings put system font_scale $scale").close()
    // The setting reaches the configuration of a new activity; give the system a moment to apply it.
    Thread.sleep(500)
}
