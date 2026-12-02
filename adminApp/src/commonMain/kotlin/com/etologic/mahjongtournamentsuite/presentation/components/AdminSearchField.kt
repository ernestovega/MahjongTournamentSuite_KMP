package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.clear_search
import mahjongtournamentsuite.adminapp.generated.resources.search
import org.jetbrains.compose.resources.stringResource

/**
 * The one search field of the admin app, the same as in the player app: the magnifier, the title "Search" and, while
 * there is text, an X that clears it (Ernesto, 2026-12-02: every screen had its own field).
 * [onClear] runs after the text is cleared, for example to give the focus back to the field.
 */
@Composable
fun AdminSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(Res.string.search),
    clearDescription: String = stringResource(Res.string.clear_search),
    onClear: () -> Unit = {},
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = true,
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = if (value.isEmpty()) {
            null
        } else {
            {
                FocusedIconButton(onClick = {
                    onValueChange("")
                    onClear()
                }) { Icon(Icons.Default.Close, contentDescription = clearDescription) }
            }
        },
    )
}
