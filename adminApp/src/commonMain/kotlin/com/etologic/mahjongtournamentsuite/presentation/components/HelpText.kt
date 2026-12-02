package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign

/**
 * The short explanation of an option, always visible under it, in small grey letters as the description of a
 * TournamentOptionSwitch. It replaces the info icons whose text only showed on hover (Ernesto, 2026-12-02).
 */
@Composable
fun HelpText(text: String, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    HelpText(AnnotatedString(text), modifier, textAlign)
}

/** [HelpText] with styled parts, for example bold titles. */
@Composable
fun HelpText(text: AnnotatedString, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = textAlign,
    )
}
