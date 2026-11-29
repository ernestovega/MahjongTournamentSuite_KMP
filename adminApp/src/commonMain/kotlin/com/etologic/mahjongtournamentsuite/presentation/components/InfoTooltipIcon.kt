package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.show_information
import org.jetbrains.compose.resources.stringResource

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun InfoTooltipIcon(
    description: String,
    contentDescription: String = stringResource(Res.string.show_information),
    /** The size of the drawn icon. The touch target stays 32 dp. */
    iconSize: Dp = 24.dp,
) {
    InfoTooltipIcon(AnnotatedString(description), contentDescription, iconSize)
}

/** [InfoTooltipIcon] with a styled [description], such as the bold labels of [boldHelpTitles]. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun InfoTooltipIcon(
    description: AnnotatedString,
    contentDescription: String = stringResource(Res.string.show_information),
    /** The size of the drawn icon. The touch target stays 32 dp. */
    iconSize: Dp = 24.dp,
) {
    AppTooltipBox(tooltip = { AppPlainTooltip { Text(description) } }) {
        FocusedIconButton(
            onClick = { toggleTooltip() },
            buttonModifier = Modifier
                .size(32.dp)
                .semantics { this.contentDescription = contentDescription },
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
