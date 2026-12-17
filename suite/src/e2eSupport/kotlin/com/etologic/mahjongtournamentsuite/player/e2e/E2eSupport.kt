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
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.etologic.mahjongtournamentsuite.SuiteRoot
import com.etologic.mahjongtournamentsuite.data.session.storedSessionUid
import com.etologic.mahjongtournamentsuite.e2e.E2E_BACKEND_URL
import com.etologic.mahjongtournamentsuite.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.e2e.E2eApi
import com.etologic.mahjongtournamentsuite.e2e.E2eBack
import com.etologic.mahjongtournamentsuite.e2e.E2ePlatform
import com.etologic.mahjongtournamentsuite.e2e.WAIT_MS
import com.etologic.mahjongtournamentsuite.e2e.field
import com.etologic.mahjongtournamentsuite.e2e.hasLabel
import com.etologic.mahjongtournamentsuite.e2e.scrollToIfHidden
import com.etologic.mahjongtournamentsuite.e2e.tap
import com.etologic.mahjongtournamentsuite.e2e.text
import com.etologic.mahjongtournamentsuite.e2e.toDebugString
import com.etologic.mahjongtournamentsuite.e2e.waitForText
import com.etologic.mahjongtournamentsuite.e2e.windowOf
import com.etologic.mahjongtournamentsuite.player.PLAYER_CHOICE_TAG
import kotlin.time.Duration.Companion.minutes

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

/**
 * Closes the "Go to my table" reminder with Later when it shows. It is a dialog that only its buttons close, so it
 * takes every tap of a test that does not deal with it. A test that wants it presses its buttons itself.
 */
fun ComposeUiTest.closeTableReminder() {
    // The dialog closes with the cross of its title (no Later since 2026-12-17); the floating button that stays
    // while the round plays says "Go to my table" too, but has no cross next to it.
    val later = hasTestTag(TABLE_REMINDER_CLOSE_TAG) and hasClickAction()
    val reminder = later and hasAnyAncestor(hasTestTag(TABLE_REMINDER_TAG))
    if (onAllNodes(reminder).fetchSemanticsNodes().isEmpty()) return
    onAllNodes(reminder).onLast().tap()
    runCatching { waitUntil(timeoutMillis = WAIT_MS) { onAllNodes(reminder).fetchSemanticsNodes().isEmpty() } }
}

private const val TABLE_REMINDER_GO = "Go to my table"

/** The tags of the reminder dialog and of the cross of its title (MY_TABLE_REMINDER_TAG, DIALOG_CLOSE_TAG). */
private const val TABLE_REMINDER_TAG = "myTableReminder"
private const val TABLE_REMINDER_CLOSE_TAG = "dialogClose"

/**
 * Opens the own page: the tab Stats of the tournament, between Tables and Info (2026-12-17: in place of the button
 * "See all your stats" of Me).
 */
fun ComposeUiTest.openOwnPage() {
    val tab = hasText("Stats") and hasClickAction()
    waitUntil(timeoutMillis = WAIT_MS) { onAllNodes(tab).fetchSemanticsNodes().isNotEmpty() }
    onAllNodes(tab).onFirst().performSemanticsAction(SemanticsActions.OnClick)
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
    if (!text.equals(TABLE_REMINDER_GO, ignoreCase = true)) closeTableReminder()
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

@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertNoText(text: String, substring: Boolean = false) {
    onAllNodes(hasText(text, substring = substring) or hasContentDescription(text, substring = substring)).assertCountEquals(0)
}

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

/** The largest text of the system that the tests use: 200 %, the largest of Android and about the largest of iOS. */
const val LARGE_TEXT_E2E_SCALE = 2f

/**
 * Opens the own table of [round] from Me. Since 2026-12-17 Me shows every own round in one table (the rows of
 * ResultsSummary, tagged "results-row-<round>") and each row opens its table. The floating buttons can sit over the
 * rows: the row gets its click action, not a touch.
 */
fun ComposeUiTest.openOwnTableOfRound(round: Int) {
    val row = hasTestTag("results-row-$round") and hasClickAction()
    waitUntil(timeoutMillis = WAIT_MS) { onAllNodes(row).fetchSemanticsNodes().isNotEmpty() }
    onAllNodes(row).onFirst().performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
}
