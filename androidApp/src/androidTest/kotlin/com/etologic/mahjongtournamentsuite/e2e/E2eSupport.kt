package com.etologic.mahjongtournamentsuite.e2e

import android.os.ParcelFileDescriptor
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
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
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.etologic.mahjongtournamentsuite.MainActivity
import com.etologic.mahjongtournamentsuite.data.network.BackendUrlOverride
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runners.model.Statement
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
class AdminAppRule {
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
        // The app opens the player part. These tests start in the admin part, as the Management button does.
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        scenario = ActivityScenario.launch(
            android.content.Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_SECTION, "admin"),
        )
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
 * The click label of the profile button of the top bar: the photo, alias and role of the signed-in user. It opens the
 * profile, which holds the Logout button. It shows when the tournament list has loaded for an admin or an editor.
 */
const val PROFILE_BUTTON = "Open profile"

/** A node whose click action has this label, such as the profile button, which has no text of its own to match. */
fun hasClickLabel(label: String): SemanticsMatcher =
    SemanticsMatcher("OnClick label = '$label'") { it.config.getOrNull(SemanticsActions.OnClick)?.label == label }

/** A node that shows the text, or describes itself with it, or has it as the label of its click action. */
internal fun hasLabel(text: String, substring: Boolean = false): SemanticsMatcher =
    hasText(text, substring = substring) or hasContentDescription(text, substring = substring) or hasClickLabel(text)

/** No enabled button with this label: the Save and Create of the forms stay in the top bar, disabled (e14d809bc). */
fun ComposeTestRule.assertNoEnabledButton(text: String) {
    onAllNodes(hasLabel(text) and hasClickAction() and isEnabled()).assertCountEquals(0)
}

@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.waitForText(text: String, substring: Boolean = false, timeoutMs: Long = WAIT_MS) {
    waitUntilAtLeastOneExists(hasLabel(text, substring), timeoutMs)
}

/** Waits until the box at the head of the list ticks (or unticks) every one of the [shown] items. */
@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.waitForAllShownSelected(shown: Int, selected: Boolean = true, timeoutMs: Long = WAIT_MS) {
    val state = if (selected) ToggleableState.On else ToggleableState.Off
    waitUntilAtLeastOneExists(
        hasContentDescription("Select all shown ($shown)") and SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, state),
        timeoutMs,
    )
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
 * Types into the sign-in form and presses the button. The admin part has no sign-in of its own: without a session it
 * shows the sign-in form of the player part, as on the web.
 */
fun ComposeTestRule.signIn(email: String, password: String = E2eAccounts.PASSWORD) {
    waitForText("Sign in")
    // After a sign-out the app opens on the public tournament list: its Sign in button opens the form.
    val emailField = hasSetTextAction() and hasText("Email")
    if (onAllNodes(emailField).fetchSemanticsNodes().isEmpty()) clickButton("Sign in")
    waitUntil(WAIT_MS) { onAllNodes(emailField).fetchSemanticsNodes().isNotEmpty() }
    onNodeWithText("Email").performTextInput(email)
    onNodeWithText("Password").performTextInput(password)
    clickButton("Sign in")
}


/**
 * Scrolls the node into view when its scrolling parent hides it. A node that already shows but sticks out of its
 * scrolling parent (the cross at the corner of the details of a player) makes performScrollTo scroll forever, so a node
 * whose middle is inside the parent is left as it is.
 */
fun SemanticsNodeInteraction.scrollToIfHidden() {
    val node = runCatching { fetchSemanticsNode() }.getOrNull() ?: return
    val parent = generateSequence(node.parent) { it.parent }.firstOrNull { it.config.contains(SemanticsActions.ScrollBy) } ?: return
    if (!parent.boundsInRoot.contains(node.boundsInRoot.center)) runCatching { performScrollTo() }
    clearOfFloatingButton()
}

/**
 * A scroll brings a node only just into view, at the bottom of the list, where the floating button of the screen (Add a
 * person, New tournament...) can cover it: a tap there would press the floating button. The list has room at its end for
 * that (FabClearance), so the node moves up out of the corner of the button.
 */
private fun SemanticsNodeInteraction.clearOfFloatingButton() {
    val node = runCatching { fetchSemanticsNode() }.getOrNull() ?: return
    val parent = generateSequence(node.parent) { it.parent }.firstOrNull { it.config.contains(SemanticsActions.ScrollBy) } ?: return
    val zone = FloatingButtonZoneDp * node.layoutInfo.density.density
    val overlap = node.boundsInRoot.center.y - (parent.boundsInRoot.bottom - zone)
    if (overlap <= 0f) return
    val scrollBy = parent.config.getOrNull(SemanticsActions.ScrollBy)?.action ?: return
    InstrumentationRegistry.getInstrumentation().runOnMainSync { scrollBy(0f, overlap) }
    InstrumentationRegistry.getInstrumentation().waitForIdleSync()
}

/** The height from the bottom of a list that a floating button and its margin can cover (FabClearance is 88 dp). */
private const val FloatingButtonZoneDp = 96f

/** Presses a button by its text. A screen title can have the same text, so only nodes that click are used. */
fun ComposeTestRule.clickButton(text: String) {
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
 * Presses an option of the "More" menu of the top bar of a tournament (Teams, Players, Stats, EMA report, Activity).
 * It opens the menu first: "More" on a wide screen, or the three-dots menu of the top bar on a phone.
 */
fun ComposeTestRule.clickMoreMenuButton(text: String) {
    // On a wide window the top bar shows some of the options of More as buttons of their own (Players, Timer Control):
    // with the menu open, a press on the top bar would only close the menu, so such a button is pressed at once.
    if (onAllNodes(hasLabel(text) and hasClickAction()).fetchSemanticsNodes().isEmpty()) openMoreMenu()
    clickButton(text)
}

/** Opens the "More" menu of the top bar of a tournament, so that its options are on screen. */
fun ComposeTestRule.openMoreMenu() {
    if (onAllNodes(hasLabel("More") and hasClickAction()).fetchSemanticsNodes().isNotEmpty()) {
        clickButton("More")
    } else {
        clickButton("Menu")
        if (onAllNodes(hasLabel("More") and hasClickAction()).fetchSemanticsNodes().isNotEmpty()) clickButton("More")
    }
    waitForIdle()
}

/**
 * Presses the Back of the form that shows [title]. A form that opens as a full-screen dialog has its Back where the
 * screen under it has another one; the click action, not a touch, makes sure that the form's is pressed.
 */
fun ComposeTestRule.clickBackOf(title: String) {
    val back = onAllNodes(hasLabel("Back") and hasClickAction() and isEnabled() and hasAnyAncestor(hasAnyDescendant(hasText(title))))
    waitUntil(WAIT_MS) { back.fetchSemanticsNodes().isNotEmpty() }
    // The screen under a form can show the same title (the New player button under the New player form): the form is
    // the window on top, the last one.
    val nodes = back.fetchSemanticsNodes()
    val top = windowOf(nodes.last())
    back[nodes.indexOfFirst { windowOf(it) == top }].performSemanticsAction(SemanticsActions.OnClick)
}

/**
 * A tap, or the click action of the node when the system refuses the touch ("Failed to inject touch input"): after
 * another activity (the Timer) the window can lose the focus for a while.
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
                    // The top window, for example a dialog, comes first. A long screen is cut at the end of the report.
                    compose.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().reversed().joinToString("\n") { it.toDebugString() }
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
 * Opens a row of the tournament list. The table scrolls sideways on a phone, so the middle of the row can be out of
 * the screen. The tap goes to the left side of the row.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.openTournament(name: String) {
    waitForText(PROFILE_BUTTON)
    // The list is lazy. A row far down is not composed until the list scrolls to it.
    waitUntil(WAIT_MS) {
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
fun ComposeTestRule.selectTable(number: Int) {
    val chip = hasTestTag("table-chip-$number")
    // The title of the table card, "Table 6". "Table 1" must not match "Table 12".
    val header = SemanticsMatcher("header of table $number") { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Table $number" } == true
    }
    var presses = 0
    waitUntil(WAIT_MS) {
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
        // A list scrolled far down can have left the chips out of its tree (game day 2-dic): back to its top, by the
        // scroll action and not by a swipe, which would pull to refresh.
        if (onAllNodes(chip).fetchSemanticsNodes().isEmpty()) {
            onAllNodes(hasScrollToIndexAction()).fetchSemanticsNodes().indices.forEach { index ->
                runCatching { onAllNodes(hasScrollToIndexAction())[index].performScrollToIndex(0) }
            }
        }
        if (onAllNodes(chip and isEnabled()).fetchSemanticsNodes().isNotEmpty()) {
            // A touch can be lost while the table recomposes (game day 2-dic): every other press uses the click action.
            presses += 1
            if (presses % 2 == 0 && onAllNodes(chip and isEnabled() and hasClickAction()).fetchSemanticsNodes().isNotEmpty()) {
                runCatching { onNode(chip and isEnabled() and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick) }
            } else {
                runCatching { onNode(chip and isEnabled()).performClick() }
            }
            Thread.sleep(300)
        }
        false
    }
}

/** Opens [round] with its tab, under the top bar. The tabs scroll sideways when they do not fit. */
fun ComposeTestRule.goToRound(round: Int) {
    val tag = hasTestTag("round_tab_$round")
    // A tab pressed while the tournament loads does nothing, so the press repeats until the tab is the selected one.
    waitUntil(WAIT_MS) {
        if (onAllNodes(tag).fetchSemanticsNodes().isEmpty()) return@waitUntil false
        if (runCatching { onAllNodes(tag).onFirst().assertIsSelected() }.isSuccess) return@waitUntil true
        // Round control in the tournament has tabs of its own: the first ones are those under the top bar.
        runCatching { onAllNodes(tag).onFirst().performScrollTo() }
        runCatching { onAllNodes(tag).onFirst().performClick() }
        false
    }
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
    onAllNodes(hasLabel(text, substring)).assertCountEquals(0)
}

/** The editable field that has this label. */
fun ComposeTestRule.field(label: String): SemanticsNodeInteraction = onNode(hasSetTextAction() and hasText(label))

/** A select field. It is not a text field, so it has the role of a dropdown list and no text action. */
fun ComposeTestRule.selectField(label: String): SemanticsNodeInteraction =
    onNode(androidx.compose.ui.test.SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.Role, androidx.compose.ui.semantics.Role.DropdownList) and hasText(label))

/**
 * Picks [option] in the select field [label]. A menu with many options starts with a search field (only the first 50
 * options compose), so the helper types the option there when the menu has one.
 */
fun ComposeTestRule.chooseInSelectField(label: String, option: String) {
    val dropdown = androidx.compose.ui.test.SemanticsMatcher.expectValue(
        androidx.compose.ui.semantics.SemanticsProperties.Role,
        androidx.compose.ui.semantics.Role.DropdownList,
    )
    val search = androidx.compose.ui.test.hasTestTag("select-search")
    val item = hasText(option) and hasClickAction() and !hasSetTextAction() and !dropdown
    selectField(label).also { runCatching { it.performScrollTo() } }.performClick()
    waitUntil(5_000) { onAllNodes(search).fetchSemanticsNodes().isNotEmpty() || onAllNodes(item).fetchSemanticsNodes().isNotEmpty() }
    if (onAllNodes(search).fetchSemanticsNodes().isNotEmpty()) onAllNodes(search).onLast().performTextInput(option)
    waitUntil(5_000) { onAllNodes(item).fetchSemanticsNodes().isNotEmpty() }
    onAllNodes(item).onLast().performClick()
    waitUntil(5_000) { onAllNodes(hasText(option) and dropdown).fetchSemanticsNodes().isNotEmpty() }
}

/** Base class of the admin app tests. */
abstract class AdminE2eTest {
    protected val app = AdminAppRule()

    @get:org.junit.Rule
    val rules: TestRule = app.chain

    protected val c get() = app.compose

    /** Runs a test. On Android the rules of the class give each test a clean app; the shared tests call it as on iOS. */
    protected fun e2e(block: () -> Unit) = block()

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

/**
 * True when the screen of a tournament is open. Its table card is titled "Table N" since 2026-11-30, so the screen has
 * no fixed title to wait for: the scrolling column of the screen marks it.
 */
fun ComposeTestRule.isTournamentScreen(): Boolean = onAllNodes(hasTestTag("tournament_scroll")).fetchSemanticsNodes().isNotEmpty()

/** Waits until the screen of a tournament is open. */
@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.waitForTournamentScreen(timeoutMs: Long = WAIT_MS) {
    waitUntil(timeoutMs) { isTournamentScreen() }
}

/** Waits until the screen of a tournament is open, or one of the texts is on the screen. */
@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.waitForTournamentScreenOr(vararg texts: String, timeoutMs: Long = WAIT_MS) {
    waitUntil(timeoutMs) { isTournamentScreen() || texts.any { isOnScreen(it) } }
}

/** Scrolls the lazy list of the screen until a text or an icon description is composed. */
@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.scrollListTo(text: String, substring: Boolean = false) {
    val matcher = hasText(text, substring = substring) or hasContentDescription(text, substring = substring)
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
 * Chooses a seat in a hand dialog. The dialog lists the seats of the winner first and then the seats of the loser.
 * The wind icons carry the wind name as description. The page behind the dialog has icons too, so the dialog entries
 * are the last ones in the tree.
 * [which] is 0 for the winner list and 1 for the loser list.
 */
fun ComposeTestRule.pickSeat(wind: String, which: Int) {
    val nodes = onAllNodes(hasContentDescription(wind), useUnmergedTree = true)
    val count = nodes.fetchSemanticsNodes().size
    nodes[count - 2 + which].performClick()
}

/** Presses the last button with this text. A dialog is the last one in the tree, so this reaches its button, not the page's. */
fun ComposeTestRule.clickLastButton(text: String) {
    onAllNodes((hasText(text) or hasContentDescription(text)) and hasClickAction()).onLast().tap()
}

/**
 * Unfolds Round control, between the round tabs and the table: it starts folded (Ernesto, 2026-11-30). The fold ignores
 * a press while the tournament loads, so the press repeats until the control shows.
 */
fun ComposeTestRule.openRoundControl() {
    val deadline = System.currentTimeMillis() + WAIT_MS
    while (true) {
        waitForIdle()
        if (onAllNodes(hasText("What the players can do")).fetchSemanticsNodes().isNotEmpty()) return
        check(System.currentTimeMillis() < deadline) { "Round control did not unfold" }
        if (onAllNodes(hasTestTag("round_control_fold")).fetchSemanticsNodes().isNotEmpty()) {
            // Not a scroll past the top: it would pull to refresh, and the fold ignores a press while the tournament loads.
            runCatching { onNode(hasTestTag("round_control_fold")).performScrollTo() }
            runCatching { onNode(hasTestTag("round_control_fold")).performClick() }
            runCatching { waitForText("What the players can do", timeoutMs = 3_000) }
        } else {
            Thread.sleep(500)
        }
    }
}

/**
 * What the shared end-to-end tests (suite/src/e2eTest) need from the platform, as E2ePlatform of iOS and the desktop.
 * Android always runs them against the local backend of the instrumentation arguments.
 */
object E2ePlatform {
    /** The back button of Android. */
    const val hasSystemBack = true

    /** A touch screen: the search of a select menu waits for a tap, so the keyboard stays closed. */
    const val focusesMenuSearch = false

    val backendUrl: String = E2E_BACKEND_URL

    val waitMs: Long = WAIT_MS

    /** Points the app at [url], the local backend or, in a test of a backend that does not answer, another address. */
    fun useBackend(url: String) {
        // The emulator reaches the computer at 10.0.2.2, not 127.0.0.1.
        BackendUrlOverride.functionsBaseUrl = url.replace("127.0.0.1", "10.0.2.2")
    }

    fun sleep(millis: Long) = Thread.sleep(millis)

    fun timeZoneId(): String = java.util.TimeZone.getDefault().id
}

/** The back of the system. */
fun ComposeTestRule.pressBack() {
    waitForIdle()
    androidx.test.espresso.Espresso.pressBack()
    waitForIdle()
}

/** The clock of the device in milliseconds, for the waits of the tests. */
fun currentTimeMillis(): Long = System.currentTimeMillis()

/** Today as the date fields show it. */
fun todayDdMmYyyy(): String = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.ROOT).format(java.util.Date())

/** A text field has the focus, so the keyboard of the device shows. */
fun ComposeTestRule.keyboardShown(): Boolean =
    onAllNodes(androidx.compose.ui.test.isFocused() and hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()

/** On Android the local backend always runs, so [block] always runs. */
fun onlyWithBackend(block: () -> Unit) = block()
