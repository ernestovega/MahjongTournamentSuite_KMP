package com.etologic.mahjongtournamentsuite.screenshots

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.AnnotatedString
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsInputModality

/** At most this many presses of Tab per screenshot, so a long list does not make the audit slow. */
private const val MAX_TABS = 60

/**
 * What the keyboard cannot do in the window on top (the screen, or its dialog or menu): a control that Tab never
 * reaches, or a Tab that takes the focus out of the dialog to the screen behind it (UX review, tanda 4, 13-dic-2026).
 * It presses Tab one time more than there are controls and remembers every control that got the focus. The keys of the
 * findings go to the same file and baseline as those of [findUnreachableContent].
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.findKeyboardProblems(): List<String> {
    // The person uses the keyboard, as the apps see it; the next screenshot starts with the mouse again.
    MtsInputModality.keyboard = true
    try {
        return pressTabs()
    } finally {
        MtsInputModality.keyboard = false
    }
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.pressTabs(): List<String> {
    val roots = onAllNodes(isRoot()).fetchSemanticsNodes(atLeastOneRootRequired = false)
    val top = roots.lastOrNull() ?: return emptyList()
    val controls = top.descendants().filter { it.isControl() }
    if (controls.isEmpty()) return emptyList()
    val topIds = top.descendants().mapTo(mutableSetOf()) { it.id } + top.id
    val reached = mutableSetOf<Int>()
    val problems = linkedSetOf<String>()
    // The control that has the focus when the screen opens is reached too. A window behind a dialog keeps the mark of
    // its own focus, the button that opened the dialog: only a focus that moves there counts as leaving the dialog.
    val focusedAtStart = onAllNodes(isRoot()).fetchSemanticsNodes(atLeastOneRootRequired = false).flatMap { it.descendants() + it }
        .filter { it.config.getOrNull(SemanticsProperties.Focused) == true }
    focusedAtStart.filter { it.id in topIds }.forEach { focused -> generateSequence(focused) { it.parent }.forEach { reached += it.id } }
    val behindAtStart = focusedAtStart.map { it.id }.filterNot { it in topIds }.toSet()
    val forward = (controls.size + 1).coerceAtMost(MAX_TABS)
    // The focus starts inside the content, so in a long screen, or a list that composes its rows as they come into
    // view, the presses forward never come back to the top bar: there it also goes back, past where it started.
    val scrolls = top.descendants().any { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
    val backward = if (forward > controls.size && !scrolls) 0 else forward + forward
    repeat(forward + backward) { press ->
        onAllNodes(isRoot()).onLast().performKeyInput {
            if (press < forward) pressKey(Key.Tab) else withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) }
        }
        waitForIdle()
        onAllNodes(isRoot()).fetchSemanticsNodes(atLeastOneRootRequired = false).flatMap { it.descendants() + it }
            .filter { it.config.getOrNull(SemanticsProperties.Focused) == true }
            .forEach { focused ->
                if (focused.id !in topIds && focused.id !in behindAtStart && roots.size > 1) problems += "\"${focused.name()}\" (Tab leaves the dialog)"
                var node: SemanticsNode? = focused
                while (node != null) {
                    reached += node.id
                    node = node.parent
                }
            }
    }
    // Only the controls that Tab could reach in that many presses: in a long list the rest come after them.
    val checked = controls.take(MAX_TABS - 1)
    checked.filter { control -> control.id !in reached && control.descendants().none { it.id in reached } }
        // A grid that the arrows walk through, such as the days of a calendar, takes one Tab for all.
        .filterNot { control -> control.inGrid { item -> item.id in reached || item.descendants().any { it.id in reached } } }
        .forEach { problems += "\"${it.name()}\" (no Tab)" }
    return problems.toList()
}

/** A shown, enabled node that the user presses or types in. */
private fun SemanticsNode.isControl(): Boolean {
    val config = config
    val pressable = config.contains(SemanticsActions.OnClick) || config.contains(SemanticsActions.SetText)
    return pressable &&
        !config.contains(SemanticsProperties.Disabled) &&
        !config.contains(SemanticsProperties.InvisibleToUser) &&
        !config.contains(SemanticsProperties.HideFromAccessibility) &&
        size.width > 0 &&
        size.height > 0
}

/** True when an ancestor is a grid (a collection of several columns) and [anyItem] holds for one of its items. */
private fun SemanticsNode.inGrid(anyItem: (SemanticsNode) -> Boolean): Boolean {
    var ancestor = parent
    while (ancestor != null) {
        val columns = ancestor.config.getOrNull(SemanticsProperties.CollectionInfo)?.columnCount ?: 0
        if (columns > 1) return ancestor.descendants().any(anyItem)
        ancestor = ancestor.parent
    }
    return false
}

private fun SemanticsNode.descendants(): List<SemanticsNode> = children.flatMap { listOf(it) + it.descendants() }

/** The text, description or role of a control, for the finding. */
private fun SemanticsNode.name(): String {
    val text = config.getOrNull(SemanticsProperties.Text)?.joinToString(" ", transform = AnnotatedString::text)?.takeIf { it.isNotBlank() }
    val description = config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")?.takeIf { it.isNotBlank() }
    val tag = config.getOrNull(SemanticsProperties.TestTag)
    val role = config.getOrNull(SemanticsProperties.Role)?.toString()
    return (text ?: description ?: tag ?: role ?: "control").replace('\n', ' ')
}
