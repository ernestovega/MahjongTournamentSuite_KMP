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
import androidx.compose.ui.test.onFirst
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
import com.etologic.mahjongtournamentsuite.player.PLAYER_CHOICE_TAG
import org.junit.rules.ExternalResource
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runners.model.Statement
import androidx.compose.ui.semantics.SemanticsNode
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import java.io.File

/** The accounts of the local test backend. See firebase/functions/src/scripts/startE2eBackend.ts. */
object E2eAccounts {
    const val PASSWORD = "Passw0rd!-e2e"
    const val ADMIN = "admin@e2e.test"
    const val EDITOR = "editor@e2e.test"
    const val OUTSIDER = "outsider@e2e.test"
    const val SEATED = "seated@e2e.test"
    const val WAITING = "waiting@e2e.test"
    const val DONE = "done@e2e.test"
    const val STRANGER = "stranger@e2e.test"
    const val PLAYER = "player@e2e.test"
    const val DISABLED = "disabled@e2e.test"
    const val EXTRA_TIME = "extra@e2e.test"
    const val TIME_OVER = "over@e2e.test"
}

/**
 * The Android emulator reaches the computer that runs the backend at 10.0.2.2. A device in Firebase Test Lab gets a
 * public address of the backend in the `e2eBackendUrl` instrumentation argument.
 */
val E2E_BACKEND_URL: String =
    InstrumentationRegistry.getArguments().getString("e2eBackendUrl") ?: "http://10.0.2.2:5055/api"

/** How long a test waits for a screen. The slow emulator of the CI runner gets more time with the `e2eWaitMs` argument. */
private val WAIT_MS: Long = InstrumentationRegistry.getArguments().getString("e2eWaitMs")?.toLongOrNull() ?: 20_000L

/** Starts every test with no saved session, and points the app to the local backend. */
class FreshAppState : ExternalResource() {
    override fun before() {
        // The Google password manager shows a "Save password?" window over the app after a sign-in.
        shell("settings put secure autofill_service null")
        BackendUrlOverride.functionsBaseUrl = E2E_BACKEND_URL
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.filesDir, "auth_session.json").delete()
        context.getSharedPreferences("mahjong_tournament_suite_preferences", 0).edit().clear().commit()
    }
}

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

@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.waitForText(text: String, substring: Boolean = false, timeoutMs: Long = WAIT_MS) {
    waitUntilAtLeastOneExists(hasLabel(text, substring), timeoutMs)
}

/**
 * Waits until [text] is the explanation of one of the info icons on the screen (Ernesto, 14-dic-2026: explanatory texts
 * live in tooltips, never in plain view). It opens the tooltip of each icon, the last ones first (a dialog comes after
 * the screen behind it), until one shows [text].
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.waitForInfoTip(text: String, substring: Boolean = false, timeoutMs: Long = WAIT_MS) {
    val icon = hasContentDescription("More information")
    val tip = hasText(text, substring = substring)
    waitUntil(timeoutMillis = timeoutMs) {
        if (onAllNodes(tip).fetchSemanticsNodes().isNotEmpty()) return@waitUntil true
        val count = onAllNodes(icon).fetchSemanticsNodes().size
        for (index in count - 1 downTo 0) {
            val icons = onAllNodes(icon)
            if (index >= icons.fetchSemanticsNodes().size) continue
            runCatching { icons[index].performScrollTo() }
            // The clickable box of the icon merges its description: the click opens the tooltip and keeps it open.
            runCatching { icons[index].performSemanticsAction(SemanticsActions.OnClick) }
            waitForIdle()
            if (runCatching { waitUntil(timeoutMillis = 1_500) { onAllNodes(tip).fetchSemanticsNodes().isNotEmpty() } }.isSuccess) return@waitUntil true
        }
        false
    }
}

@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.waitForNoText(text: String, substring: Boolean = false, timeoutMs: Long = WAIT_MS) {
    waitUntilDoesNotExist(hasLabel(text, substring), timeoutMs)
}

fun SemanticsNodeInteractionsProvider.text(text: String, substring: Boolean = false): SemanticsNodeInteraction =
    onNodeWithText(text, substring = substring)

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

/** Presses a button by its text. A screen title can have the same text, so only nodes that click are used. */
/** A node whose click action has this label, such as the profile button with the photo and the name. */
private fun hasClickLabel(label: String): SemanticsMatcher =
    SemanticsMatcher("OnClick label = '$label'") { it.config.getOrNull(SemanticsActions.OnClick)?.label == label }

/** A node that shows the text, or describes itself with it, or has it as the label of its click action. */
private fun hasLabel(text: String, substring: Boolean = false): SemanticsMatcher =
    hasText(text, substring = substring) or hasContentDescription(text, substring = substring) or hasClickLabel(text)


/**
 * Scrolls the node into view when its scrolling parent hides it. A node that already shows but sticks out of its
 * scrolling parent (the cross at the corner of the details of a player) makes performScrollTo scroll forever, so a node
 * whose middle is inside the parent is left as it is.
 */
fun SemanticsNodeInteraction.scrollToIfHidden() {
    val node = runCatching { fetchSemanticsNode() }.getOrNull() ?: return
    val parent = generateSequence(node.parent) { it.parent }.firstOrNull { it.config.contains(SemanticsActions.ScrollBy) } ?: return
    if (parent.boundsInRoot.contains(node.boundsInRoot.center)) return
    runCatching { performScrollTo() }
}

/**
 * Opens the own page: the tab Stats of the tournament, between Tables and Info (2026-12-17: in place of the button
 * "See all your stats" of Me).
 */
fun ComposeTestRule.openOwnPage() {
    val tab = hasText("Stats") and hasClickAction()
    waitUntil(WAIT_MS) { onAllNodes(tab).fetchSemanticsNodes().isNotEmpty() }
    onAllNodes(tab).onFirst().performSemanticsAction(SemanticsActions.OnClick)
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
    if (!text.equals(TABLE_REMINDER_GO, ignoreCase = true)) closeTableReminder()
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

/** The id of the root of the tree that holds the node: one tree for each window (the screen, each dialog). */
private fun windowOf(node: SemanticsNode): Int = generateSequence(node) { it.parent }.last().id

/**
 * A tap, or the click action of the node when the system refuses the touch ("Failed to inject touch input"): the window
 * can lose the focus for a while, for example while the system shows a notice.
 */
fun SemanticsNodeInteraction.tap() {
    try {
        performClick()
    } catch (error: AssertionError) {
        // A touch can fail with either message.
        val refused = listOf("Failed to inject touch input", "Failed to perform OnClick action")
        if (refused.none { error.message?.contains(it) == true }) throw error
        // A button that went away took the touch (Save, Start timer): a second press would repeat it. The tree can be
        // missing for a moment while the screen recomposes, so the button counts as gone only after a few looks.
        repeat(4) { look ->
            if (runCatching { fetchSemanticsNode() }.isSuccess) {
                performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                return
            }
            if (look < 3) Thread.sleep(300)
        }
    }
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

/** The texts, descriptions and clickable nodes on the screen, as an indented list. */
fun SemanticsNode.toDebugString(depth: Int = 0): String {
    val texts = config.getOrNull(SemanticsProperties.Text)?.joinToString("|") { it.text }.orEmpty()
    val editable = config.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()
    val description = config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString("|").orEmpty()
    val parts = listOf(texts, editable, description).filter { it.isNotEmpty() }
    val line = "  ".repeat(depth) + parts.joinToString(" / ") + if (config.contains(SemanticsActions.OnClick)) " [click]" else ""
    val own = if (parts.all { it == "-" } && !config.contains(SemanticsActions.OnClick)) "" else line
    return (listOf(own) + children.map { it.toDebugString(depth + 1) }).filter { it.isNotBlank() }.joinToString("\n")
}

/** Writes the screen to the log. Use it while writing a test: adb logcat -s E2E */
fun ComposeTestRule.dumpScreen(label: String) {
    val tree = onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().joinToString("\n") { it.toDebugString() }
    tree.chunked(3500).forEachIndexed { index, part -> android.util.Log.i("E2E", "[$label $index]\n$part") }
}

/** Runs a shell command as the shell user and waits until it ends. */
fun shell(command: String): String {
    val descriptor = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
    return ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { it.readBytes().decodeToString() }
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

/** Lets the app run for a while. The test clock only moves when the test moves it, so never use Thread.sleep alone. */
fun ComposeTestRule.settle(frames: Int = 6) {
    repeat(frames) {
        mainClock.advanceTimeBy(300)
        waitForIdle()
        Thread.sleep(100)
    }
}

@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.assertNoText(text: String, substring: Boolean = false) {
    onAllNodes(hasText(text, substring = substring) or hasContentDescription(text, substring = substring)).assertCountEquals(0)
}

/** The editable field that has this label. */
fun ComposeTestRule.field(label: String): SemanticsNodeInteraction = onNode(hasSetTextAction() and hasText(label))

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

fun SemanticsNodeInteraction.performTextReplacementText(text: String) = performTextReplacement(text)

/** True when a text is on the screen now. */
fun ComposeTestRule.isOnScreen(text: String): Boolean =
    // While a window opens or closes (the Timer) the app can have no compose tree for a moment: nothing is on the screen.
    runCatching { onAllNodes(hasText(text) or hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty() }.getOrElse { error ->
        if (error.message?.contains("No compose hierarchies found") == true) false else throw error
    }

/** Waits until one of the texts is on the screen. */
@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.waitForAnyText(vararg texts: String, timeoutMs: Long = WAIT_MS) {
    waitUntil(timeoutMs) { texts.any { isOnScreen(it) } }
}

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

/** Presses the last button with this text. A dialog is the last one in the tree, so this reaches its button, not the page's. */
fun ComposeTestRule.clickLastButton(text: String) {
    onAllNodes((hasText(text) or hasContentDescription(text)) and hasClickAction()).onLast().tap()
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

/** Closes the "Go to my table" notice of a player whose round plays, with the cross of its title, when it shows. */
fun ComposeTestRule.closeTableReminder() {
    // The dialog closes with the cross of its title (no Later since 2026-12-17); the floating button that stays
    // while the round plays says "Go to my table" too, but has no cross next to it.
    val later = hasTestTag(TABLE_REMINDER_CLOSE_TAG) and hasClickAction()
    val reminder = later and androidx.compose.ui.test.hasAnyAncestor(hasTestTag(TABLE_REMINDER_TAG))
    if (onAllNodes(reminder).fetchSemanticsNodes().isEmpty()) return
    onAllNodes(reminder).onLast().tap()
    runCatching { waitUntil(WAIT_MS) { onAllNodes(reminder).fetchSemanticsNodes().isEmpty() } }
}

private const val TABLE_REMINDER_GO = "Go to my table"

/** The tags of the reminder dialog and of the cross of its title (MY_TABLE_REMINDER_TAG, DIALOG_CLOSE_TAG). */
private const val TABLE_REMINDER_TAG = "myTableReminder"
private const val TABLE_REMINDER_CLOSE_TAG = "dialogClose"

/** The back of the system. */
fun ComposeTestRule.pressBack() {
    waitForIdle()
    androidx.test.espresso.Espresso.pressBack()
    waitForIdle()
}

/** On Android the local backend always runs, so [block] always runs. */
fun onlyWithBackend(block: () -> Unit) = block()

/** The largest text of the system that the tests use: 200 %, the largest of Android. */
const val LARGE_TEXT_E2E_SCALE = 2f

/** Sets the size of the text of the system, as the accessibility settings do. */
private fun setSystemFontScale(scale: Float) {
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    automation.executeShellCommand("settings put system font_scale $scale").close()
    // The setting reaches the configuration of a new activity; give the system a moment to apply it.
    Thread.sleep(500)
}

/**
 * Opens the own table of [round] from Me. Since 2026-12-17 Me shows every own round in one table (the rows of
 * ResultsSummary, tagged "results-row-<round>") and each row opens its table. The floating buttons can sit over the
 * rows: the row gets its click action, not a touch.
 */
fun ComposeTestRule.openOwnTableOfRound(round: Int) {
    val row = hasTestTag("results-row-$round") and hasClickAction()
    waitUntil(timeoutMillis = WAIT_MS) { onAllNodes(row).fetchSemanticsNodes().isNotEmpty() }
    onAllNodes(row).onFirst().performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
}
