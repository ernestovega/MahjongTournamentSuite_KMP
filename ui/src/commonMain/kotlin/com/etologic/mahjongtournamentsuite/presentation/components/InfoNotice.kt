package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A card that explains why something cannot be done now, so it is not missed among the plain lines of a screen.
 * An ⓘ at the start and the text, on the secondary container color.
 */
@Composable
fun InfoNotice(text: String, modifier: Modifier = Modifier) {
    MtsNotice(text, tone = MtsNoticeTone.Neutral, modifier = modifier, icon = Icons.Outlined.Info)
}
