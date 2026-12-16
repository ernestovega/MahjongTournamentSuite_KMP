package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The arrows walk through every menu of the apps (12-dic-2026: Down did nothing in a Material menu, so a keyboard
 * could open a menu but not reach its items).
 */
@OptIn(ExperimentalTestApi::class)
class MtsDropdownMenuUiTest {
    private val chosen = mutableListOf<String>()

    private fun ComposeUiTest.show(count: Int = 4) = setContent {
        var open by mutableStateOf(true)
        MtsTheme {
            Box {
                MtsDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    (1..count).forEach { n ->
                        DropdownMenuItem(text = { Text("Item $n") }, onClick = { chosen += "Item $n" }, modifier = Modifier.testTag("item-$n"))
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.key(tag: String, key: Key) {
        onNodeWithTag(tag).performKeyInput { pressKey(key) }
        waitForIdle()
    }

    @Test
    fun downAndUpMoveBetweenTheItemsAndEnterChoosesTheFocusedOne() = runComposeUiTest {
        show()
        key("item-1", Key.DirectionDown)
        onNodeWithTag("item-1").assertIsFocused()
        key("item-1", Key.DirectionDown)
        onNodeWithTag("item-2").assertIsFocused()
        key("item-2", Key.DirectionDown)
        onNodeWithTag("item-3").assertIsFocused()
        key("item-3", Key.DirectionUp)
        onNodeWithTag("item-2").assertIsFocused()
        key("item-2", Key.Enter)
        assertEquals(listOf("Item 2"), chosen)
    }

    @Test
    fun theArrowsReachTheItemsOfALongMenuThatScrolls() = runComposeUiTest {
        show(count = 40)
        key("item-1", Key.DirectionDown)
        repeat(29) { key("item-${it + 1}", Key.DirectionDown) }
        onNodeWithTag("item-30").assertIsFocused()
        key("item-30", Key.Enter)
        assertEquals(listOf("Item 30"), chosen)
    }
}
