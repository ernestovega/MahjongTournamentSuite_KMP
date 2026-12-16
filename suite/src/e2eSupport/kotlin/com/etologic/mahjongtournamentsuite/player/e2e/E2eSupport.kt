@file:OptIn(ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.compose.ui.test.waitUntilDoesNotExist
import androidx.compose.ui.unit.Density
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.etologic.mahjongtournamentsuite.SuiteRoot
import com.etologic.mahjongtournamentsuite.data.session.storedSessionUid
import com.etologic.mahjongtournamentsuite.e2e.E2eBack
import com.etologic.mahjongtournamentsuite.e2e.E2ePlatform
import com.etologic.mahjongtournamentsuite.player.PLAYER_CHOICE_TAG
import kotlin.time.Duration.Companion.minutes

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

/** The local test backend. The iOS simulator reaches the Mac that runs it at 127.0.0.1. */
val E2E_BACKEND_URL: String = E2ePlatform.backendUrl ?: "http://127.0.0.1:5055/api"

/** How long a test waits for a screen. The slow emulator of the CI runner gets more time with the `e2eWaitMs` argument. */
private val WAIT_MS: Long = E2ePlatform.waitMs

/**
 * The app under test: [SuiteRoot] in a Compose test of the iOS simulator, as the iOS app shows it. Unlike Android, no
 * activity starts: [launch] composes the app again, and [close] removes it.
 */
class PlayerApp {
    lateinit var compose: ComposeUiTest
    private var run by mutableIntStateOf(0)
    private var shown by mutableStateOf(false)

    /** Runs [block] with a clean app pointed at the local backend. A failure adds the texts on the screen. */
    fun runTest(block: () -> Unit) = runTest(fontScale = 1f, block = block)

    /** Runs [block] with the text of the system at [fontScale] (2 = the 200 % of the largest text of Android and iOS). */
    fun runTest(fontScale: Float, block: () -> Unit) {
        // Without a backend (the normal test run) the end-to-end tests do nothing.
        if (E2ePlatform.backendUrl == null) return
        E2ePlatform.resetAppState()
        // Like on Android, the admin part runs on a tablet (an iPad on its side) and the player part on a phone (an
        // iPhone). E2E_FORM=phone or E2E_FORM=tablet runs every test on the other one too.
        val screen = E2ePlatform.screen(tablet = false)
        var failure: Throwable? = null
        try {
            runOnScreen(screen, fontScale, block) { failure = it }
        } catch (error: IllegalStateException) {
            // Removing the app after a failed test can make the navigation library fail too, which hides the failure.
            throw failure ?: error
        }
    }

    private fun runOnScreen(screen: E2ePlatform.Screen, fontScale: Float, block: () -> Unit, onFailure: (Throwable) -> Unit) {
        val density = Density(screen.density.density, fontScale)
        runSkikoComposeUiTest(size = screen.size, density = density, testTimeout = 30.minutes) {
            compose = this
            setContent {
                if (shown) {
                    // The back of the system, which the tests send with pressBack. On a device it is the swipe from the
                    // left edge.
                    CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides E2eBack.owner) {
                        key(run) {
                            SuiteRoot(
                                initial = null,
                                startRequest = null,
                                onStartHandled = {},
                                post = { action -> action() },
                                storedSessionUid = ::storedSessionUid,
                                onPartShown = {},
                            )
                        }
                    }
                }
            }
            try {
                block()
            } catch (error: Throwable) {
                val screen = runCatching {
                    // The top window, for example a dialog, comes first. A long screen is cut at the end of the report.
                    onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().reversed().joinToString("\n") { it.toDebugString() }
                }.getOrElse { "(no screen: ${it.message})" }
                throw AssertionError("${error.message}\n--- screen ---\n$screen", error).also(onFailure)
            } finally {
                // Let a running screen change end before the test ends. Ending during it can crash the navigation library.
                runCatching {
                    mainClock.advanceTimeBy(2_000)
                    waitForIdle()
                }
            }
        }
    }

    fun launch() {
        E2ePlatform.useBackend(E2E_BACKEND_URL)
        launchKeepingBackend()
    }

    /** Saves a session for the account, so the app starts already signed in. */
    fun signInThroughFile(email: String) {
        E2ePlatform.writeSession(E2eApi.sessionFileText(email))
    }

    /** Starts the app with the backend address that the test has set. */
    fun launchKeepingBackend() {
        // A build with Firebase settings asks for the analytics consent. The test accepts it before the start.
        E2ePlatform.acceptTelemetry()
        run++
        shown = true
        repeat(50) {
            if (runCatching { compose.waitForIdle() }.isSuccess) return
            E2ePlatform.sleep(200)
        }
    }

    fun close() {
        runCatching {
            compose.mainClock.advanceTimeBy(2_000)
            compose.waitForIdle()
        }
        shown = false
        runCatching { compose.waitForIdle() }
    }
}

@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitForText(text: String, substring: Boolean = false, timeoutMs: Long = WAIT_MS) {
    waitUntilAtLeastOneExists(hasLabel(text, substring), timeoutMs)
}

/**
 * Waits until [text] is the explanation of one of the info icons on the screen (Ernesto, 14-dic-2026: explanatory texts
 * live in tooltips, never in plain view). It opens the tooltip of each icon, the last ones first (a dialog comes after
 * the screen behind it), until one shows [text].
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitForInfoTip(text: String, substring: Boolean = false, timeoutMs: Long = WAIT_MS) {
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
fun ComposeUiTest.waitForNoText(text: String, substring: Boolean = false, timeoutMs: Long = WAIT_MS) {
    waitUntilDoesNotExist(hasLabel(text, substring), timeoutMs)
}

fun SemanticsNodeInteractionsProvider.text(text: String, substring: Boolean = false): SemanticsNodeInteraction = onNodeWithText(text, substring = substring)

/**
 * Opens the sign-in form. Everything is public, so the app opens on the tournament list and the Sign in button of the
 * top bar opens the form.
 */
fun ComposeUiTest.openSignIn() {
    val emailField = hasSetTextAction() and hasText("Email")
    waitForText("Sign in")
    if (onAllNodes(emailField).fetchSemanticsNodes().isEmpty()) clickButton("Sign in")
    waitUntil(timeoutMillis = WAIT_MS) { onAllNodes(emailField).fetchSemanticsNodes().isNotEmpty() }
}

/** Types into the sign-in form and presses the button. */
fun ComposeUiTest.signIn(email: String, password: String = E2eAccounts.PASSWORD) {
    openSignIn()
    onNodeWithText("Email").performTextInput(email)
    onNodeWithText("Password").performTextInput(password)
    clickButton("Sign in")
}

/** Presses a button by its text. A screen title can have the same text, so only nodes that click are used. */
/** A node whose click action has this label, such as the profile button with the photo and the name. */
private fun hasClickLabel(label: String): SemanticsMatcher = SemanticsMatcher("OnClick label = '$label'") { it.config.getOrNull(SemanticsActions.OnClick)?.label == label }

/** A node that shows the text, or describes itself with it, or has it as the label of its click action. */
private fun hasLabel(text: String, substring: Boolean = false): SemanticsMatcher = hasText(text, substring = substring) or hasContentDescription(text, substring = substring) or hasClickLabel(text)

/**
 * Closes the "Go to my table" reminder with Later when it shows. It is a dialog that only its buttons close, so it
 * takes every tap of a test that does not deal with it. A test that wants it presses its buttons itself.
 */
fun ComposeUiTest.closeTableReminder() {
    // The floating button that stays while the round plays says "Go to my table" too, but has no Later next to it.
    val later = hasText(TABLE_REMINDER_LATER, ignoreCase = true) and hasClickAction()
    val reminder = later and hasAnyAncestor(hasAnyDescendant(hasText(TABLE_REMINDER_GO, ignoreCase = true) and hasClickAction()))
    if (onAllNodes(reminder).fetchSemanticsNodes().isEmpty()) return
    onAllNodes(reminder).onLast().tap()
    runCatching { waitUntil(timeoutMillis = WAIT_MS) { onAllNodes(reminder).fetchSemanticsNodes().isEmpty() } }
}

private const val TABLE_REMINDER_GO = "Go to my table"
private const val TABLE_REMINDER_LATER = "Later"

/** The id of the root of the tree that holds the node: one tree for each window (the screen, each dialog). */
private fun windowOf(node: SemanticsNode): Int = generateSequence(node) { it.parent }.last().id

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
 * Opens the own page from Me: the button "See all your stats" is under the place in Me, where the floating "Go to my
 * table" can cover it, so it gets its click action instead of a touch.
 */
fun ComposeUiTest.openOwnPage() {
    waitUntil(timeoutMillis = WAIT_MS) { onAllNodes(hasTestTag("me-player")).fetchSemanticsNodes().isNotEmpty() }
    onNode(hasTestTag("me-player")).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
}

/**
 * Opens the table with [text] (such as "Table 6") from the card "Tables" of a player page. The card shows one round at a
 * time behind its round tabs (2026-12-15), so each round is tried until the table shows. The floating buttons can sit
 * over the card: the table gets its click action, not a touch.
 */
fun ComposeUiTest.openTableOfTablesCard(text: String) {
    val card = androidx.compose.ui.test.hasTestTag("tables-card")
    waitUntil(timeoutMillis = WAIT_MS) { onAllNodes(card).fetchSemanticsNodes().isNotEmpty() }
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

fun ComposeUiTest.clickButton(text: String) {
    if (!text.equals(TABLE_REMINDER_GO, ignoreCase = true) && !text.equals(TABLE_REMINDER_LATER, ignoreCase = true)) closeTableReminder()
    val label = hasLabel(text)
    // The screens turn their buttons off while they load. A tap on a button that is off does nothing.
    if (onAllNodes(label and hasClickAction()).fetchSemanticsNodes().isNotEmpty()) {
        waitUntil(timeoutMillis = WAIT_MS) { onAllNodes(label and hasClickAction() and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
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
    // A full-screen dialog has its button where the screen under it has the same one (the Back of a form). On Android a
    // touch there can still reach the screen under it, so the button of the dialog gets its click action instead.
    // The floating "Go to my table" of the round in play can sit over a button near the bottom: a touch there would open
    // the table, so a button under it gets its click action too.
    if (nodes.map(::windowOf).distinct().size > 1 || button.isUnderTheTableButton()) {
        button.performSemanticsAction(SemanticsActions.OnClick)
    } else {
        button.tap()
    }
}

/** Whether the floating "Go to my table" covers the middle of the node. */
private fun SemanticsNodeInteraction.isUnderTheTableButton(): Boolean {
    val node = runCatching { fetchSemanticsNode() }.getOrNull() ?: return false
    val root = generateSequence(node) { it.parent }.last()
    fun SemanticsNode.all(): Sequence<SemanticsNode> = sequenceOf(this) + children.asSequence().flatMap { it.all() }
    val fab = root.all().firstOrNull { other ->
        other.id != node.id &&
            other.config.contains(SemanticsActions.OnClick) &&
            other.config.getOrElse(SemanticsProperties.Text) { emptyList() }.any { it.text.equals(TABLE_REMINDER_GO, ignoreCase = true) }
    } ?: return false
    return fab.boundsInRoot.contains(node.boundsInRoot.center)
}

/**
 * A tap, or the click action of the node when the system refuses the touch ("Failed to inject touch input"): the window
 * can lose the focus for a while, for example while the system shows a notice.
 */
fun SemanticsNodeInteraction.tap() {
    try {
        performClick()
    } catch (error: AssertionError) {
        if (error.message?.contains("Failed to inject touch input") != true) throw error
        performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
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

/** Writes the screen to the output of the test. Use it while writing a test. */
fun ComposeUiTest.dumpScreen(label: String) {
    val tree = onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().joinToString("\n") { it.toDebugString() }
    println("E2E [$label]\n$tree")
}

/**
 * Opens a tournament of the list with a tap on its card, and then its [tab] when one is given ("Tables", "Registrations").
 * A tournament opens on Me while the signed-in player plays it, or on Info (2026-12-09).
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.openTournament(name: String, tab: String? = null) {
    closeTableReminder()
    scrollListTo(name)
    val card = hasText(name) and hasClickAction()
    waitUntil(timeoutMillis = WAIT_MS) { onAllNodes(card).fetchSemanticsNodes().isNotEmpty() }
    runCatching { onAllNodes(card)[0].performScrollTo() }
    onAllNodes(card)[0].performClick()
    if (tab != null) {
        waitUntil(timeoutMillis = WAIT_MS) { onAllNodes(hasText(tab) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText(tab) and hasClickAction())[0].performClick()
    }
}

/** Presses the chip of a table in the row of table chips. */
fun ComposeUiTest.selectTable(number: Int) {
    onAllNodes(hasClickAction() and hasAnyDescendant(hasText(number.toString())), useUnmergedTree = true)[0].performClick()
}

/** Lets the app run for a while. The test clock only moves when the test moves it, so never use Thread.sleep alone. */
fun ComposeUiTest.settle(frames: Int = 6) {
    repeat(frames) {
        mainClock.advanceTimeBy(300)
        waitForIdle()
        E2ePlatform.sleep(100)
    }
}

@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertNoText(text: String, substring: Boolean = false) {
    onAllNodes(hasText(text, substring = substring) or hasContentDescription(text, substring = substring)).assertCountEquals(0)
}

/** The editable field that has this label. */
fun ComposeUiTest.field(label: String): SemanticsNodeInteraction = onNode(hasSetTextAction() and hasText(label))

/** Base class of the player app tests. Each test runs its body with [e2e]. */
abstract class PlayerE2eTest {
    protected val app = PlayerApp()

    protected val c: ComposeUiTest get() = app.compose

    /** Runs a test: a clean app, the local backend, and the screen in the message of a failure. */
    protected fun e2e(block: () -> Unit) = app.runTest(block)

    /** Runs a test as [e2e] with the largest text of the system (200 %), as Android and iOS allow. */
    protected fun e2eLargeText(block: () -> Unit) = app.runTest(fontScale = LARGE_TEXT_E2E_SCALE, block = block)

    /** Starts the app with a saved session of the account. [ready] is a text that shows when the first screen has loaded. */
    protected fun start(email: String, ready: String = "Test - Live ongoing tournament") {
        app.signInThroughFile(email)
        app.launch()
        // A long list of tournaments (a wide window shows them all) can have it further down.
        c.scrollListTo(ready)
    }
}

fun SemanticsNodeInteraction.performTextInputText(text: String) = performTextInput(text)

fun SemanticsNodeInteraction.performTextReplacementText(text: String) = performTextReplacement(text)

/** True when a text is on the screen now. */
fun ComposeUiTest.isOnScreen(text: String): Boolean = onAllNodes(hasText(text) or hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty()

/** Waits until one of the texts is on the screen. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitForAnyText(vararg texts: String, timeoutMs: Long = WAIT_MS) {
    waitUntil(timeoutMillis = timeoutMs) { texts.any { isOnScreen(it) } }
}

/**
 * Scrolls the lazy list of the screen until a text is composed. It finds the text as waitForText does: a card whose title
 * shows in capitals (a phone) still says its name in its click label.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.scrollListTo(text: String, substring: Boolean = false) {
    val matcher = hasLabel(text, substring)
    waitUntil(timeoutMillis = WAIT_MS) {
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
fun ComposeUiTest.pickPlayer(index: Int) {
    // With a big text the choices are taller than the dialog: the choice is scrolled into view first, or the tap lands
    // outside the dialog and closes it.
    onAllNodesWithTag(PLAYER_CHOICE_TAG)[index].apply { scrollToIfHidden() }.performClick()
}

/** Presses the last button with this text. A dialog is the last one in the tree, so this reaches its button, not the page's. */
fun ComposeUiTest.clickLastButton(text: String) {
    onAllNodes((hasText(text) or hasContentDescription(text)) and hasClickAction()).onLast().tap()
}

/**
 * Types the score of a hand. The phone and tablet apps type it on the numpad of the dialog (the field is read only);
 * without the numpad, in the field.
 */
fun ComposeUiTest.typeHandScore(score: String) {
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

/** The back of the system: the swipe from the left edge on iOS, the back button on Android. */
fun ComposeUiTest.pressBack() {
    waitForIdle()
    runOnIdle { E2eBack.input.backCompleted() }
    waitForIdle()
}

/** Runs [block] only when the local backend runs. The normal test run has none, and the tests then do nothing. */
fun onlyWithBackend(block: () -> Unit) {
    if (E2ePlatform.backendUrl != null) block()
}

/** The largest text of the system that the tests use: 200 %, the largest of Android and about the largest of iOS. */
const val LARGE_TEXT_E2E_SCALE = 2f
