package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.clear_search
import mahjongtournamentsuite.adminapp.generated.resources.search
import org.jetbrains.compose.resources.stringResource

/**
 * The search field of the admin app: the [MtsSearchBox] of both apps, with the texts of the admin app (Ernesto,
 * 2026-12-02 and 2026-12-06). It is open while it fits; on a narrow window it folds into a magnifier button.
 * [modifier] goes on the row, [fieldModifier] on the text field (a focus requester), [tag] is the test tag of the text
 * field. [onClear] runs after the X cleared the text, for example to give the focus back to the field.
 */
@Composable
fun AdminSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    tag: String = "admin-search",
    label: String = stringResource(Res.string.search),
    clearDescription: String = stringResource(Res.string.clear_search),
    onClear: () -> Unit = {},
) {
    MtsSearchBox(
        value = value,
        onValueChange = onValueChange,
        hint = label,
        searchDescription = stringResource(Res.string.search),
        clearDescription = clearDescription,
        modifier = modifier,
        fieldModifier = fieldModifier,
        tag = tag,
        onClear = onClear,
    )
}
