package com.etologic.mahjongtournamentsuite.presentation.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The wheel on a control that opens a screen opens it in a new tab of the browser, and the click does nothing here. */
@OptIn(ExperimentalTestApi::class)
class NewTabTest {
    private val opened = mutableListOf<Any>()
    private val clicks = mutableListOf<String>()
    private val opener = NewTabOpener { route ->
        opened += route
        true
    }

    @Composable
    private fun Controls(withOpener: Boolean = true) {
        CompositionLocalProvider(LocalNewTabOpener provides opener.takeIf { withOpener }) {
            Box(Modifier.size(300.dp).testTag("outer").opensInNewTab("outer-route").clickable { clicks += "outer" }) {
                Box(Modifier.align(Alignment.BottomEnd).size(100.dp).testTag("inner").opensInNewTab("inner-route").clickable { clicks += "inner" })
            }
        }
    }

    @Test
    fun theWheelOpensTheScreenInANewTabAndNotHere() = runComposeUiTest {
        setContent { Controls() }
        onNodeWithTag("outer").performMouseInput {
            moveTo(topLeft + Offset(10f, 10f))
            press(MouseButton.Tertiary)
            release(MouseButton.Tertiary)
        }
        waitForIdle()
        assertEquals(listOf<Any>("outer-route"), opened)
        assertTrue(clicks.isEmpty())
    }

    @Test
    fun ctrlClickOpensTheScreenInANewTabAndNotHere() = runComposeUiTest {
        setContent { Controls() }
        onNodeWithTag("inner").performKeyInput { keyDown(Key.CtrlLeft) }
        onNodeWithTag("inner").performMouseInput { click() }
        onNodeWithTag("inner").performKeyInput { keyUp(Key.CtrlLeft) }
        waitForIdle()
        assertEquals(listOf<Any>("inner-route"), opened)
        assertTrue(clicks.isEmpty())
    }

    @Test
    fun theInnermostControlOpensItsOwnScreen() = runComposeUiTest {
        setContent { Controls() }
        onNodeWithTag("inner").performMouseInput {
            moveTo(center)
            press(MouseButton.Tertiary)
            release(MouseButton.Tertiary)
        }
        waitForIdle()
        assertEquals(listOf<Any>("inner-route"), opened)
    }

    @Test
    fun aPlainClickGoesOnAsUsual() = runComposeUiTest {
        setContent { Controls() }
        onNodeWithTag("inner").performClick()
        waitForIdle()
        assertEquals(listOf("inner"), clicks)
        assertTrue(opened.isEmpty())
    }

    @Test
    fun withoutAnOpenerNothingChanges() = runComposeUiTest {
        setContent { Controls(withOpener = false) }
        onNodeWithTag("inner").performMouseInput {
            moveTo(center)
            press(MouseButton.Tertiary)
            release(MouseButton.Tertiary)
        }
        // A mouse click after the mouse: a touch while the cursor is in fails on iOS ("Cursor is entered").
        onNodeWithTag("inner").performMouseInput { click(center) }
        waitForIdle()
        assertTrue(opened.isEmpty())
        assertEquals(listOf("inner"), clicks)
    }

    @Test
    fun aCardThatOpensAScreenOpensItInANewTab() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalNewTabOpener provides opener) {
                MtsCard(onClick = OpenScreen("card-route") { clicks += "card" }) { Text("Card") }
            }
        }
        onNodeWithText("Card").performMouseInput {
            moveTo(center)
            press(MouseButton.Tertiary)
            release(MouseButton.Tertiary)
        }
        waitForIdle()
        assertEquals(listOf<Any>("card-route"), opened)
        onNodeWithText("Card").performMouseInput { click(center) }
        waitForIdle()
        assertEquals(listOf("card"), clicks)
    }

    @Test
    fun aCardThatOpensSomethingElsewhereRunsItsNewTabActionWithoutAnOpener() = runComposeUiTest {
        setContent {
            MtsCard(onClick = OpenElsewhere(inNewTab = { clicks += "new tab" }) { clicks += "here" }) { Text("Other app") }
        }
        onNodeWithText("Other app").performMouseInput {
            moveTo(center)
            press(MouseButton.Tertiary)
            release(MouseButton.Tertiary)
        }
        // A mouse click after the mouse: a touch while the cursor is in fails on iOS ("Cursor is entered").
        onNodeWithText("Other app").performMouseInput { click(center) }
        waitForIdle()
        assertEquals(listOf("new tab", "here"), clicks)
    }

    @Test
    fun aClickOnAnItemKeepsTheScreenOfThatItem() {
        val open = OpenItemScreen({ id: Int -> if (id > 0) "item-$id" else null }) { id -> clicks += "open $id" }
        assertEquals("item-2", open.forItem(2).screenRoute)
        assertEquals("item-3", open.screenRouteFor(3))
        assertEquals(null, open.forItem(0).screenRoute, "an item without a screen is a plain click")
        open.forItem(0)()
        open.forItem(2)()
        assertEquals(listOf("open 0", "open 2"), clicks)
        val plain: (Int) -> Unit = { clicks += "plain $it" }
        assertEquals(null, plain.forItem(1).screenRoute)
        assertEquals(null, plain.screenRouteFor(1))
    }
}
