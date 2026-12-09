package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale

/**
 * One choice among several, such as the whole tournament or one of its rounds: an outlined button with the chosen
 * option and an arrow, that opens the list of the options. Only one option is chosen at a time, so it reads as one
 * choice, and the same button chooses the round of the ranking and of the statistics in both apps (Ernesto,
 * 2026-12-09: the round chips did not look like a list of one choice).
 */
@Composable
fun <K> MenuChoiceButton(
    options: List<SelectOption<K>>,
    selected: K,
    onSelect: (K) -> Unit,
    modifier: Modifier = Modifier,
    tag: String? = null,
) {
    val menu = rememberSelectMenuState()
    val label = options.firstOrNull { it.key == selected }?.label ?: options.firstOrNull()?.label.orEmpty()
    Box(modifier) {
        DebouncedOutlinedButton(
            onClick = menu::open,
            modifier = Modifier.heightIn(min = 44.dp).let { if (tag != null) it.testTag(tag) else it },
            contentPadding = PaddingValues(start = 12.dp, end = 4.dp),
        ) {
            ButtonText(label, maxLines = 1)
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, Modifier.size(24.dp.withTextScale()))
        }
        SelectMenu(menu, options, selected, onSelect)
    }
}
