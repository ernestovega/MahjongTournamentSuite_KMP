package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.Composable

/**
 * The credits of the admin app, from the More menu of the list of tournaments and of a tournament: the gong of the Timer
 * and Twemoji (flags and icons).
 */
@Composable
fun AdminCreditsDialog(onDismiss: () -> Unit) {
    CreditsDialog(credits = listOf(gongCredit(), twemojiCredit()), onDismiss = onDismiss)
}
