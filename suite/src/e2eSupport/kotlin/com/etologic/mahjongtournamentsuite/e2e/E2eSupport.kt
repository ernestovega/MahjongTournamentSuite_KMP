@file:OptIn(ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onFirst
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
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.etologic.mahjongtournamentsuite.SuiteRoot
import com.etologic.mahjongtournamentsuite.SuiteSection
import com.etologic.mahjongtournamentsuite.SuiteStart
import com.etologic.mahjongtournamentsuite.data.session.storedSessionUid
import com.etologic.mahjongtournamentsuite.presentation.platform.externalScreenForTests
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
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
internal val WAIT_MS: Long = E2ePlatform.waitMs

/**
 * The app under test: [SuiteRoot] in a Compose test of the iOS simulator, as the iOS app shows it. Unlike Android, no
 * activity starts: [launch] composes the app again, and [close] removes it.
 */
class AdminApp {
    lateinit var compose: ComposeUiTest
    private var run by mutableIntStateOf(0)
    private var shown by mutableStateOf(false)

    /** The timer, the rankings or the QR: a sheet over the app on iOS, shown here over the app. Back closes it. */
    private var sheet by mutableStateOf<(@Composable () -> Unit)?>(null)

    /** Runs [block] with a clean app pointed at the local backend. A failure adds the texts on the screen. */
    fun runTest(block: () -> Unit) {
        // Without a backend (the normal test run) the end-to-end tests do nothing.
        if (E2ePlatform.backendUrl == null) return
        E2ePlatform.resetAppState()
        // Like on Android, the admin part runs on a tablet (an iPad on its side) and the player part on a phone (an
        // iPhone). E2E_FORM=phone or E2E_FORM=tablet runs every test on the other one too.
        val screen = E2ePlatform.screen(tablet = true)
        sheet = null
        externalScreenForTests = { content -> sheet = content }
        var passed = false
        failure = null
        try {
            runTestOnScreen(screen, block) { passed = true }
        } catch (error: IllegalStateException) {
            // The same failure of the navigation library when the app is removed after a failed test hides the failure.
            failure?.let { throw it }
            // A test that ends on a screen opened over another one that never showed (the tournament under its players)
            // makes the navigation library fail when the test removes the app. The test itself passed, so this is not
            // a failure of the app. Android's run-e2e-tests.sh treats it the same way.
            if (!passed || !error.isNavigationTeardown()) throw error
        } finally {
            externalScreenForTests = null
        }
    }

    /** The failure of the running test, kept in case removing the app fails afterwards and hides it. */
    private var failure: Throwable? = null

    private fun Throwable.isNavigationTeardown(): Boolean = generateSequence(this) { it.cause }.any { it.message.orEmpty().contains("to be moved to 'DESTROYED'") }

    private fun runTestOnScreen(screen: E2ePlatform.Screen, block: () -> Unit, onPassed: () -> Unit) {
        runSkikoComposeUiTest(size = screen.size, density = screen.density, testTimeout = 30.minutes) {
            compose = this
            setContent {
                if (shown) {
                    // The back of the system, which the tests send with pressBack. On a device it is the swipe from the
                    // left edge.
                    CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides E2eBack.owner) {
                        val open = sheet
                        // Under a sheet the app stays composed, like on iOS, but out of reach of the tests.
                        Box(if (open != null) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize()) {
                            key(run) {
                                SuiteRoot(
                                    initial = SuiteStart(SuiteSection.ADMIN),
                                    startRequest = null,
                                    onStartHandled = {},
                                    post = { action -> action() },
                                    storedSessionUid = ::storedSessionUid,
                                    onPartShown = {},
                                )
                            }
                        }
                        if (open != null) {
                            key(open) {
                                Box(Modifier.fillMaxSize()) { open() }
                                NavigationBackHandler(
                                    state = rememberNavigationEventState(NavigationEventInfo.None),
                                    isBackEnabled = true,
                                    onBackCompleted = { sheet = null },
                                )
                            }
                        }
                    }
                }
            }
            try {
                block()
                onPassed()
            } catch (error: Throwable) {
                val screen = runCatching {
                    // The top window, for example a dialog, comes first. A long screen is cut at the end of the report.
                    onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().reversed().joinToString("\n") { it.toDebugString() }
                }.getOrElse { "(no screen: ${it.message})" }
                throw AssertionError("${error.message}\n--- screen ---\n$screen", error).also { failure = it }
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
 * The click label of the profile button of the top bar: the photo, alias and role of the signed-in user. It opens the
 * profile, which holds the Logout button. It shows when the tournament list has loaded for an admin or an editor.
 */
const val PROFILE_BUTTON = "Open profile"

/** A node whose click action has this label, such as the profile button, which has no text of its own to match. */
fun hasClickLabel(label: String): SemanticsMatcher = SemanticsMatcher("OnClick label = '$label'") { it.config.getOrNull(SemanticsActions.OnClick)?.label == label }

/** A node that shows the text, or describes itself with it, or has it as the label of its click action. */
internal fun hasLabel(text: String, substring: Boolean = false): SemanticsMatcher = hasText(text, substring = substring) or hasContentDescription(text, substring = substring) or hasClickLabel(text)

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

/**
 * Waits until the box "Select all shown ([shown])" of a list head is ticked, or clear with [selected] false. The head no
 * longer says how many are selected: the count is in its buttons (16-dic-2026).
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitForAllShownSelected(shown: Int, selected: Boolean = true, timeoutMs: Long = WAIT_MS) {
    val state = if (selected) ToggleableState.On else ToggleableState.Off
    waitUntilAtLeastOneExists(
        hasContentDescription("Select all shown ($shown)") and SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, state),
        timeoutMs,
    )
}

fun SemanticsNodeInteractionsProvider.text(text: String, substring: Boolean = false): SemanticsNodeInteraction = onNodeWithText(text, substring = substring)

/**
 * Types into the sign-in form and presses the button. The admin part has no sign-in of its own: without a session it
 * shows the sign-in form of the player part, as on the web.
 */
fun ComposeUiTest.signIn(email: String, password: String = E2eAccounts.PASSWORD) {
    waitForText("Sign in")
    // After a sign-out the app opens on the public tournament list: its Sign in button opens the form.
    val emailField = hasSetTextAction() and hasText("Email")
    if (onAllNodes(emailField).fetchSemanticsNodes().isEmpty()) clickButton("Sign in")
    waitUntil(timeoutMillis = WAIT_MS) { onAllNodes(emailField).fetchSemanticsNodes().isNotEmpty() }
    onNodeWithText("Email").performTextInput(email)
    onNodeWithText("Password").performTextInput(password)
    clickButton("Sign in")
}

/** The id of the root of the tree that holds the node: one tree for each window (the screen, each dialog). */
internal fun windowOf(node: SemanticsNode): Int = generateSequence(node) { it.parent }.last().id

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

fun ComposeUiTest.clickButton(text: String) {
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
    if (nodes.map(::windowOf).distinct().size > 1) button.performSemanticsAction(SemanticsActions.OnClick) else button.tap()
}

/**
 * Presses the Back of the form that shows [title]. A form that opens as a full-screen dialog has its Back where the
 * screen under it has another one; the click action, not a touch, makes sure that the form's is pressed.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.clickBackOf(title: String) {
    val back = onAllNodes(hasLabel("Back") and hasClickAction() and isEnabled() and hasAnyAncestor(hasAnyDescendant(hasText(title))))
    waitUntil(timeoutMillis = WAIT_MS) { back.fetchSemanticsNodes().isNotEmpty() }
    // The screen under a form can show the same title (the New player button under the New player form): the form is
    // the window on top, the last one.
    val nodes = back.fetchSemanticsNodes()
    val top = windowOf(nodes.last())
    back[nodes.indexOfFirst { windowOf(it) == top }].performSemanticsAction(SemanticsActions.OnClick)
}

/**
 * Presses an option of the "More" menu of the top bar of a tournament (Teams, Players, Stats, EMA report, Activity).
 * It opens the menu first: "More" on a wide screen, or the three-dots menu of the top bar on a phone.
 */
fun ComposeUiTest.clickMoreMenuButton(text: String) {
    // On a wide window the top bar shows some of the options of More as buttons of their own (Players, Timer Control):
    // with the menu open, a press on the top bar would only close the menu, so such a button is pressed at once.
    if (onAllNodes(hasLabel(text) and hasClickAction()).fetchSemanticsNodes().isEmpty()) openMoreMenu()
    clickButton(text)
}

/** Opens the "More" menu of the top bar of a tournament, so that its options are on screen. */
fun ComposeUiTest.openMoreMenu() {
    if (onAllNodes(hasLabel("More") and hasClickAction()).fetchSemanticsNodes().isNotEmpty()) {
        clickButton("More")
    } else {
        clickButton("Menu")
        if (onAllNodes(hasLabel("More") and hasClickAction()).fetchSemanticsNodes().isNotEmpty()) clickButton("More")
    }
    waitForIdle()
}

/**
 * A tap, or the click action of the node when the system refuses the touch ("Failed to inject touch input"): after
 * another activity (the Timer) the window can lose the focus for a while.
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
 * Opens a row of the tournament list. The table scrolls sideways on a phone, so the middle of the row can be out of
 * the screen. The tap goes to the left side of the row.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.openTournament(name: String) {
    waitForText(PROFILE_BUTTON)
    // The list is lazy. A row far down is not composed until the list scrolls to it.
    waitUntil(timeoutMillis = WAIT_MS) {
        if (onAllNodes(hasText(name)).fetchSemanticsNodes().isEmpty()) {
            onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().indices.forEach { index ->
                runCatching { onAllNodes(hasScrollToNodeAction())[index].performScrollToNode(hasText(name)) }
            }
        }
        onAllNodes(hasText(name)).fetchSemanticsNodes().isNotEmpty()
    }
    // The click action of the card, not a touch: a card that the list scrolled to its edge can sit under the search
    // and the filters above the list, and a touch there would reach them.
    onNode(hasClickAction() and hasAnyDescendant(hasText(name)), useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
}

/**
 * Presses the chip of a table in the row of table chips and waits until the screen shows that table.
 * A chip stays off until its table loads, and the row scrolls, so the chip is brought into view and pressed once it is on.
 */
fun ComposeUiTest.selectTable(number: Int) {
    val chip = hasTestTag("table-chip-$number")
    // The title of the table card, "Table 6". "Table 1" must not match "Table 12".
    val header = SemanticsMatcher("header of table $number") { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Table $number" } == true
    }
    waitUntil(timeoutMillis = WAIT_MS) {
        // Round control lists its tables as "Table N" too (game day 3-dic): the chip of the table must be the selected one.
        if (onAllNodes(header).fetchSemanticsNodes().isNotEmpty() && onAllNodes(chip and isSelected()).fetchSemanticsNodes().isNotEmpty()) {
            return@waitUntil true
        }
        // The chips are at the top of the card of the table, which scrolls with the screen. A scroll past the top would
        // pull to refresh and load the tournament again, so the scroll goes to the chip itself.
        runCatching { onNode(chip).performScrollTo() }
        onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().indices.forEach { index ->
            runCatching { onAllNodes(hasScrollToNodeAction())[index].performScrollToNode(chip) }
        }
        if (onAllNodes(chip and isEnabled()).fetchSemanticsNodes().isNotEmpty()) {
            runCatching { onNode(chip and isEnabled()).performClick() }
            E2ePlatform.sleep(300)
        }
        false
    }
}

/** Opens [round] with its tab, under the top bar. The tabs scroll sideways when they do not fit. */
fun ComposeUiTest.goToRound(round: Int) {
    val tag = hasTestTag("round_tab_$round")
    // A tab pressed while the tournament loads does nothing, so the press repeats until the tab is the selected one.
    waitUntil(timeoutMillis = WAIT_MS) {
        if (onAllNodes(tag).fetchSemanticsNodes().isEmpty()) return@waitUntil false
        if (runCatching { onAllNodes(tag).onFirst().assertIsSelected() }.isSuccess) return@waitUntil true
        // Round control in the tournament has tabs of its own: the first ones are those under the top bar.
        runCatching { onAllNodes(tag).onFirst().performScrollTo() }
        runCatching { onAllNodes(tag).onFirst().performClick() }
        false
    }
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
    onAllNodes(hasLabel(text, substring)).assertCountEquals(0)
}

/** No button with this label works: a Save or Create of a form stays greyed out in the top bar until the form changes. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertNoEnabledButton(text: String) {
    onAllNodes(hasLabel(text) and androidx.compose.ui.test.hasClickAction() and androidx.compose.ui.test.isEnabled()).assertCountEquals(0)
}

/** The editable field that has this label. */
fun ComposeUiTest.field(label: String): SemanticsNodeInteraction = onNode(hasSetTextAction() and hasText(label))

/** A select field. It is not a text field, so it has the role of a dropdown list and no text action. */
fun ComposeUiTest.selectField(label: String): SemanticsNodeInteraction = onNode(androidx.compose.ui.test.SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.Role, androidx.compose.ui.semantics.Role.DropdownList) and hasText(label))

/**
 * Picks [option] in the select field [label]. A menu with many options starts with a search field (only the first 50
 * options compose), so the helper types the option there when the menu has one.
 */
fun ComposeUiTest.chooseInSelectField(label: String, option: String) {
    val dropdown = androidx.compose.ui.test.SemanticsMatcher.expectValue(
        androidx.compose.ui.semantics.SemanticsProperties.Role,
        androidx.compose.ui.semantics.Role.DropdownList,
    )
    val search = androidx.compose.ui.test.hasTestTag("select-search")
    val item = hasText(option) and hasClickAction() and !hasSetTextAction() and !dropdown
    selectField(label).also { runCatching { it.performScrollTo() } }.performClick()
    waitUntil(timeoutMillis = 5_000) { onAllNodes(search).fetchSemanticsNodes().isNotEmpty() || onAllNodes(item).fetchSemanticsNodes().isNotEmpty() }
    if (onAllNodes(search).fetchSemanticsNodes().isNotEmpty()) onAllNodes(search).onLast().performTextInput(option)
    waitUntil(timeoutMillis = 5_000) { onAllNodes(item).fetchSemanticsNodes().isNotEmpty() }
    onAllNodes(item).onLast().performClick()
    waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText(option) and dropdown).fetchSemanticsNodes().isNotEmpty() }
}

/** Base class of the admin app tests. Each test runs its body with [e2e]. */
abstract class AdminE2eTest {
    protected val app = AdminApp()

    protected val c: ComposeUiTest get() = app.compose

    /** Runs a test: a clean app, the local backend, and the screen in the message of a failure. */
    protected fun e2e(block: () -> Unit) = app.runTest(block)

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
fun ComposeUiTest.isOnScreen(text: String): Boolean = onAllNodes(hasText(text) or hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty()

/** Waits until one of the texts is on the screen. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitForAnyText(vararg texts: String, timeoutMs: Long = WAIT_MS) {
    waitUntil(timeoutMillis = timeoutMs) { texts.any { isOnScreen(it) } }
}

/**
 * True when the screen of a tournament is open. Its table card is titled "Table N" since 2026-11-30, so the screen has
 * no fixed title to wait for: the scrolling column of the screen marks it.
 */
fun ComposeUiTest.isTournamentScreen(): Boolean = onAllNodes(hasTestTag("tournament_scroll")).fetchSemanticsNodes().isNotEmpty()

/** Waits until the screen of a tournament is open. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitForTournamentScreen(timeoutMs: Long = WAIT_MS) {
    waitUntil(timeoutMillis = timeoutMs) { isTournamentScreen() }
}

/** Waits until the screen of a tournament is open, or one of the texts is on the screen. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitForTournamentScreenOr(vararg texts: String, timeoutMs: Long = WAIT_MS) {
    waitUntil(timeoutMillis = timeoutMs) { isTournamentScreen() || texts.any { isOnScreen(it) } }
}

/** Scrolls the lazy list of the screen until a text or an icon description is composed. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.scrollListTo(text: String, substring: Boolean = false) {
    val matcher = hasText(text, substring = substring) or hasContentDescription(text, substring = substring)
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
 * Chooses a seat in a hand dialog. The dialog lists the seats of the winner first and then the seats of the loser.
 * The wind icons carry the wind name as description. The page behind the dialog has icons too, so the dialog entries
 * are the last ones in the tree.
 * [which] is 0 for the winner list and 1 for the loser list.
 */
fun ComposeUiTest.pickSeat(wind: String, which: Int) {
    val nodes = onAllNodes(hasContentDescription(wind), useUnmergedTree = true)
    val count = nodes.fetchSemanticsNodes().size
    nodes[count - 2 + which].performClick()
}

/** Presses the last button with this text. A dialog is the last one in the tree, so this reaches its button, not the page's. */
fun ComposeUiTest.clickLastButton(text: String) {
    onAllNodes((hasText(text) or hasContentDescription(text)) and hasClickAction()).onLast().tap()
}

/** The back of the system: the swipe from the left edge on iOS, the back button on Android. */
fun ComposeUiTest.pressBack() {
    waitForIdle()
    runOnIdle { E2eBack.input.backCompleted() }
    waitForIdle()
}

/**
 * The back of the system for the app under test. The app is not in a window of UIKit, so the tests give it its own
 * dispatcher and send the back there.
 */
object E2eBack {
    private val dispatcher = NavigationEventDispatcher()
    val input = DirectNavigationEventInput().also { dispatcher.addInput(it) }
    val owner = object : NavigationEventDispatcherOwner {
        override val navigationEventDispatcher = dispatcher
    }
}

/** Today on the clock of the device, as the date fields of the app show it: 28/11/2026. */
fun todayDdMmYyyy(): String {
    val today = kotlin.time.Clock.System.now().toLocalDateTime(kotlinx.datetime.TimeZone.currentSystemDefault()).date
    return "${today.day.toString().padStart(2, '0')}/${today.month.number.toString().padStart(2, '0')}/${today.year}"
}

/** A text field has the focus, so the keyboard of the device shows. */
fun ComposeUiTest.keyboardShown(): Boolean = onAllNodes(isFocused() and hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()

/** The clock of the device in milliseconds, for the waits of the tests. */
fun currentTimeMillis(): Long = kotlin.time.Clock.System.now().toEpochMilliseconds()

/** Runs [block] only when the local backend runs. The normal test run has none, and the tests then do nothing. */
fun onlyWithBackend(block: () -> Unit) {
    if (E2ePlatform.backendUrl != null) block()
}

/**
 * Unfolds Round control, between the round tabs and the table: it starts folded (Ernesto, 2026-11-30). The fold ignores
 * a press while the tournament loads, so the press repeats until the control shows.
 */
fun ComposeUiTest.openRoundControl() {
    val deadline = currentTimeMillis() + WAIT_MS
    while (true) {
        waitForIdle()
        if (onAllNodes(hasText("What the players can do")).fetchSemanticsNodes().isNotEmpty()) return
        check(currentTimeMillis() < deadline) { "Round control did not unfold" }
        if (onAllNodes(hasTestTag("round_control_fold")).fetchSemanticsNodes().isNotEmpty()) {
            // Not a scroll past the top: it would pull to refresh, and the fold ignores a press while the tournament loads.
            runCatching { onNode(hasTestTag("round_control_fold")).performScrollTo() }
            runCatching { onNode(hasTestTag("round_control_fold")).performClick() }
            runCatching { waitForText("What the players can do", timeoutMs = 3_000) }
        } else {
            E2ePlatform.sleep(500)
        }
    }
}
